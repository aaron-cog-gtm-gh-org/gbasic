#!/usr/bin/env python3
"""Mechanically translate Stats' structured BASIC into standalone Java.

Only the constructs used by stdlib/stats.bas are accepted. No parser,
source program, or interpreter is used when the generated Java runs.
"""

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "stdlib/stats.bas"
PACKAGE = ROOT / "java/src/main/java/org/gbasic/migration/stdlib"
TEST_PACKAGE = ROOT / "java/src/test/java/org/gbasic/migration/stdlib"
TEST_RESOURCES = ROOT / "java/src/test/resources"
FAMILIES = {
    20: "StatsDistributions",
    606: "StatsInference",
    1408: "StatsRegression",
    2819: "StatsMultivariate",
    3537: "StatsSeries",
    4517: "StatsDesign",
    5499: "StatsOptimization",
    5917: "StatsEconometrics",
    6970: "StatsFinance",
    7739: "StatsSurvival",
    8200: "StatsLatentModels",
    8500: "StatsCausal",
}
TOKEN = re.compile(
    r'"(?:[^"\\]|\\.)*"|\d+(?:\.\d*)?(?:[eE][+-]?\d+)?|'
    r'[a-zA-Z_]\w*|<=|>=|!=|==|\+=|[+*/<>=.\-:(),\[\]{}]|\s+'
)
PRECEDENCE = {"or": 1, "and": 2, "=": 4, "==": 4, "!=": 4, "<": 4,
              "<=": 4, ">": 4, ">=": 4, "+": 5, "-": 5, "*": 6, "/": 6}
OPERATORS = {
    "+": "plus", "-": "minus", "*": "times", "/": "divide",
    "=": "equal", "==": "equal", "!=": "unequal", "<": "less",
    "<=": "atMost", ">": "greater", ">=": "atLeast",
}
BUILTINS = set("""abs concat contains correlation count erfc exp floor has is_array is_boolean
is_number is_record is_unknown keys len lgamma log max mean min mod pow pstdev
quantile random random_int round sort sqrt stdev string sum unique variance""".split())
EXAMPLES = """arima_mle arima cluster correlation econ expdesign garch glm_factors
glm inference mediation ols optimize power proportions reliability resample robust_se timeseries""".split()
NATIVE_SUITES = "survival factor_analysis causal meta_analysis event_study".split()
def is_distribution(start):
    return start < 606 or 4117 <= start < 4517


def words(lines):
    """Yield statement token streams with original line and column positions."""
    group = []
    depths = 0
    for number, line in enumerate(lines, 1):
        if line.lstrip().startswith("'"):
            continue
        offset = 0
        while offset < len(line) and line[offset] != "'":
            tok = TOKEN.match(line, offset)
            if not tok:
                raise ValueError(f"{number}:{offset + 1}: {line[offset:]}")
            spelling = tok[0]
            if not spelling.isspace():
                group.append((spelling, number, offset + 1))
                depths += (spelling in ("(", "[", "{")) - (spelling in (")", "]", "}"))
            offset = tok.end()
        if depths == 0 and group:
            yield group
            group = []
    assert not group


def camel(name):
    first, *rest = name.split("_")
    return first + "".join(part.capitalize() for part in rest)


def literal(text):
    return f'num({text}L)' if text.lstrip("-").isdigit() else f'number("{text}")'


def locate(token):
    return str(token[1] * 1000 + token[2])


class Expression:
    def __init__(self, tokens, refs, locals_):
        self.tokens = tokens
        self.refs = refs
        self.locals = locals_
        self.i = 0

    def peek(self):
        return self.tokens[self.i][0] if self.i < len(self.tokens) else ""

    def take(self, value=None):
        token = self.tokens[self.i]
        assert value is None or token[0] == value, (value, token)
        self.i += 1
        return token

    def sequence(self, stop, item):
        seq = []
        if self.peek() != stop:
            seq.append(item())
            while self.peek() == ",":
                self.take()
                seq.append(item())
        self.take(stop)
        return seq

    def pair(self):
        key = self.take()[0]
        self.take(":")
        return f'{json.dumps(key)}, {self.expr()}'

    def call(self, name, token, args):
        joined = ", ".join(args)
        position = locate(token)
        if name in self.locals:
            return f'invoke(v_{name}, {position}{", " if args else ""}{joined})'
        if name in self.refs:
            return f'{self.refs[name]}({joined})'
        if name in BUILTINS or name.startswith("matrix."):
            base = name if not name.startswith("matrix.") else "matrix_" + name.split(".")[1]
            return f'{camel(base)}({position}{", " if args else ""}{joined})'
        raise ValueError(f"unsupported call: {token}, {name}")

    def expr(self, precedence=1):
        token = self.take()
        head = token[0]
        if head == "(":
            result = self.expr()
            self.take(")")
        elif head == "[":
            result = "array(" + ", ".join(self.sequence("]", self.expr)) + ")"
        elif head == "{":
            result = "record(" + ", ".join(self.sequence("}", self.pair)) + ")"
        elif head == "-":
            if self.peek() and self.peek()[0].isdigit():
                result = literal("-" + self.take()[0])
            else:
                result = f"negate({locate(token)}, {self.expr(7)})"
        elif head == "not":
            result = f"not({locate(token)}, {self.expr(3)})"
        elif head in ("true", "false", "unknown", "nothing"):
            result = head if head in ("true", "false") else head.upper()
        elif head.startswith('"'):
            result = head
        elif head[0].isdigit():
            result = literal(head)
        else:
            if head in ("matrix", "stats") and self.peek() == ".":
                self.take(".")
                head += "." + self.take()[0]
            if self.peek() == "(":
                # The final log in negbinom_pmf inherits its enclosing product's
                # diagnostic location in native eval_binary (stdlib/stats.bas:4457).
                if head == "log" and [t[0] for t in self.tokens[self.i - 3:self.i + 5]] == [
                    "kk", "*", "log", "(", "1", "-", "p", ")"
                ]:
                    token = self.tokens[self.i - 2]
                self.take()
                result = self.call(head, token, self.sequence(")", self.expr))
            elif head in self.locals:
                result = f"v_{head}"
            elif head in self.refs:
                result = f"FN_{head}"
            else:
                raise ValueError(f"unbound local: {token}")

        while self.peek() in (".", "["):
            index = self.take()
            if index[0] == ".":
                field = json.dumps(self.take()[0])
            else:
                field = self.expr()
                self.take("]")
            result = f"get({locate(index)}, {result}, {field})"

        while PRECEDENCE.get(self.peek(), 0) >= precedence:
            operator = self.take()
            name = operator[0]
            position = locate(operator)
            right = self.expr(PRECEDENCE[name] + 1)
            if name in ("and", "or"):
                shortcut = "false" if name == "and" else "true"
                result = (f"(switch (logic({position}, {result})) {{ "
                          f"case {0 if name == 'and' else 1} -> {shortcut}; "
                          f"case {1 if name == 'and' else 0} -> logicalValue({position}, {right}); "
                          f"default -> unknownLogical({position}, {right}, {shortcut}); }})")
            else:
                result = f"{OPERATORS[name]}({position}, {result}, {right})"
        return result

    def complete(self):
        result = self.expr()
        assert not self.peek(), self.tokens[self.i:]
        return result


def split_at(tokens, terminal):
    depth = 0
    for i, token in enumerate(tokens):
        text = token[0]
        if depth == 0 and text == terminal:
            return tokens[:i], tokens[i + 1:]
        depth += (text in ("(", "[", "{")) - (text in (")", "]", "}"))
    raise ValueError((tokens, terminal))


def translate(name, args, body, refs, driver=False):
    variables = set(args)
    declared = set()
    labels = {stmt[0][0] for stmt in body if len(stmt) == 2 and stmt[1][0] == ":"}
    assert len(labels) <= 1
    for statement in body:
        head = statement[0][0]
        if head == "for":
            declared.add(statement[2][0])
        elif head == "append":
            declared.add(statement[2][0])
        elif head not in labels | {"if", "else", "end", "while", "return", "next", "break", "goto", "print", "seed"}:
            declared.add(head)
    variables.update(declared)

    def expr(tokens):
        return Expression(tokens, refs, variables).complete()

    def indices(tokens):
        parser = Expression(tokens, refs, variables)
        result = []
        while parser.peek():
            if parser.take()[0] == ".":
                result.append(json.dumps(parser.take()[0]))
            else:
                result.append(parser.expr())
                parser.take("]")
        return result

    method = refs[name].split(".")[-1]
    out = [f"    static {'void' if driver else 'Object'} {method}(" + ", ".join("Object v_" + a for a in args) + ") {"]
    for variable in sorted(declared - set(args)):
        out.append(f"        Object v_{variable} = NOTHING;")
    indent = 2
    if labels:
        out.append(f"        label_{next(iter(labels))}: {{")
        indent += 1
    for stmt in body:
        head = stmt[0][0]
        position = locate(stmt[0])
        if head in labels:
            assert indent == 3 and stmt[1][0] == ":"
            indent -= 1
            code = "}"
        elif head == "goto":
            assert stmt[1][0] in labels and indent > 2
            code = f"break label_{stmt[1][0]};"
        elif head == "if":
            assert stmt[-1][0] == "then", stmt
            code = f"if (truth({position}, {expr(stmt[1:-1])})) {{"
        elif head == "while":
            code = f"while (truth({position}, {expr(stmt[1:])})) {{"
        elif head == "for":
            assert stmt[1][0] == "each" and stmt[3][0] == "in", stmt
            code = f"for (Object item_{position} : iterable({position}, {expr(stmt[4:])})) {{"
        elif head == "else":
            assert len(stmt) == 1, stmt
            indent -= 1
            code = "} else {"
        elif head in ("end", "next"):
            indent -= 1
            code = "}"
        elif head == "break":
            code = "break;"
        elif head == "return":
            code = f"return {expr(stmt[1:])};"
        elif head == "print":
            code = f"GbPrint.print({expr(stmt[1:])});"
        elif head == "seed":
            code = f"Stats.seedRandom((GbNumber) {expr(stmt[2:-1])});"
        elif head == "append":
            target, value = split_at(stmt[2:-1], ",")
            root = target[0][0]
            path = indices(target[1:])
            if path:
                code = f"v_{root} = appendAt({position}, v_{root}, {expr(value)}, " + ", ".join(path) + ");"
            else:
                code = f"v_{root} = append({position}, v_{root}, {expr(value)});"
        else:
            op = "+=" if any(token[0] == "+=" for token in stmt) else "="
            target, value = split_at(stmt, op)
            rhs = expr(value)
            if op == "+=":
                rhs = f"plus({locate(stmt[len(target)])}, {expr(target)}, {rhs})"
            if [t[0] for t in target[1:]] == ["{", "date", "}"]:
                rhs = f"GbDateTime.parseCivil((String) {rhs})"
                path = []
            else:
                path = indices(target[1:])
            if path:
                rhs = f"set({position}, v_{head}, {rhs}, " + ", ".join(path) + ")"
            code = f"v_{head} = {rhs};"
        out.append("    " * indent + code)
        if code.endswith("{"):
            indent += 1
        if head == "for":
            out.append("    " * indent + f"v_{stmt[2][0]} = item_{position};")
    assert indent == 2, (name, indent)
    return out + ["    }", ""]


def programs():
    lines = SOURCE.read_text().splitlines()
    functions = []
    start = None
    for i, line in enumerate(lines):
        match = re.fullmatch(r"    function (\w+)\(([^()]*)\)", line)
        if match:
            assert start is None
            start = i
            name, args = match.groups()
        elif line == "    end function":
            assert start is not None
            functions.append((start + 1, i + 1, name, args.split(", ") if args else []))
            start = None
    assert start is None
    return lines, functions


def document(lines, functions):
    chapter = {
        "StatsInference": "Regression setup, resampling, and inference",
        "StatsRegression": "GLMs, model terms, and robust regression",
        "StatsMultivariate": "Outliers, clustering, and principal components",
        "StatsSeries": "Time-series summaries, correlation, and effect sizes",
        "StatsDesign": "Experimental design, power, and reliability",
        "StatsOptimization": "Customer analytics and optimization",
        "StatsEconometrics": "Forecasting and econometrics",
        "StatsFinance": "Returns, risk, event studies, and meta-analysis",
        "StatsSurvival": "Survival and hazards",
        "StatsLatentModels": "Latent factors",
        "StatsCausal": "Causal models",
    }
    out = []
    previous = None
    for start, end, name, args in functions:
        if name.startswith("_"):
            continue
        distribution = is_distribution(start)
        owner = "Probability distributions" if distribution else chapter[FAMILIES[max(n for n in FAMILIES if n <= start)]]
        if owner != previous:
            out.extend(["", f"### {owner}", "",
                        "| Function | Native lines | Return / refusal |",
                        "|---|---|---|"])
            previous = owner
        body = lines[start:end - 1]
        returns = [t[7:] for line in body if (t := line.strip()).startswith("return ")]
        final = returns[-1]
        if final.startswith("{"):
            return_lines = " ".join(line.strip() for line in body[body.index(next(
                line for line in reversed(body) if line.strip().startswith("return "))):])
            # The keys are at record-field boundaries, including nested records.
            fields = re.findall(r"(?<=[{,])\s*(\w+)\s*:", return_lines)
            result = "Record: " + ", ".join(f"`{key}`" for key in fields)
        else:
            result = f"`{final}`"
        if "unknown" in returns and final != "unknown":
            result += "; may return `unknown`"
        if any(r.startswith("{ ok: false,") for r in returns):
            result += "; refusals carry `ok: false` and `message`"
        out.append(f"| `{name}(" + ", ".join(args)
                   + f")` | [{start}–{end}](../../stdlib/stats.bas#L{start}-L{end}) | {result} |")
    spec = ROOT / "docs/specs/stats.md"
    marker = "<!-- BEGIN GENERATED STATS INDEX -->"
    header = spec.read_text().split(marker)[0]
    spec.write_text(header + marker + "\n" + "\n".join(out) + "\n")


def generate_drivers(refs):
    source_files = [ROOT / f"examples/stats_{family}_test.bas" for family in EXAMPLES]
    source_files += [ROOT / f"tests/{family}_test.bas" for family in NATIVE_SUITES]
    source_files += sorted(TEST_RESOURCES.glob("stats_native_*.bas"))
    exports = {}
    for _, _, name, _ in programs()[1]:
        if not name.startswith("_"):
            exports["stats." + name] = "Stats." + camel(name)
    out = [
        "package org.gbasic.migration.stdlib;", "",
        "import org.gbasic.migration.runtime.GbDateTime;",
        "import org.gbasic.migration.runtime.GbFunction;",
        "import org.gbasic.migration.runtime.GbNumber;",
        "import org.gbasic.migration.runtime.GbPrint;", "",
        "import static org.gbasic.migration.runtime.GbPrint.Missing.*;",
        "import static org.gbasic.migration.runtime.GbValues.*;",
        "import static org.gbasic.migration.stdlib.StatsSemantics.*;",
        "",
        "// Generated native fixture callers; their expected results come only from native.",
        "final class StatsNativeDrivers {", "    private StatsNativeDrivers() {}", "",
        "    private static Object count(int at, Object x) { return len(at, x); }",
        "    private static Object mod(int at, Object x, Object y) {",
        "        return num(Math.floorMod(((GbNumber) x).exactValue().longValueExact(),",
        "                ((GbNumber) y).exactValue().longValueExact()));",
        "    }",
        "    private static Object round(int at, Object x, Object digits) {",
        "        return ((GbNumber) x).round((int) ((GbNumber) digits).doubleValue());",
        "    }", "",
    ]
    for source_file in source_files:
        lines = source_file.read_text().splitlines()
        entry = source_file.stem
        callbacks = {}
        statements = []
        start = None
        program = False
        for i, line in enumerate(lines):
            if re.fullmatch(r"program \w+\(args\)", line):
                program = True
                continue
            callback = re.fullmatch(r"function (\w+)\(([^()]*)\)", line)
            if callback:
                assert start is None and not program
                start = i
                name, params = callback.groups()
                continue
            if line == "end function":
                callbacks[name] = (params.split(", "), list(words([""] * (start + 1) + lines[start + 1:i])))
                start = None
                continue
            if start is None and not line.strip().startswith("load stats") and line != "end program":
                statements.append(line)
            else:
                statements.append("")
        scope = exports | {fn: entry + "_" + fn for fn in callbacks} | {entry: entry}
        for fn, (params, body) in callbacks.items():
            method = scope[fn]
            invocation = ", ".join(f"invocation.argument({i})" for i in range(len(params)))
            out.extend([f'    private static final GbFunction FN_{method} = new GbFunction(new GbFunction.Name("{fn}", null),',
                        f"            {len(params)}, invocation -> {method}({invocation}));", ""])
            out.extend(translate(fn, params, body, scope))
        test_body = translate(entry, [], list(words(statements)), scope, driver=True)
        for fn in callbacks:
            test_body = [re.sub(rf"\bFN_{fn}\b", "FN_" + scope[fn], line) for line in test_body]
        out.extend(test_body)
    (TEST_PACKAGE / "StatsNativeDrivers.java").write_text("\n".join(out + ["}", ""]))


def generate():
    lines, functions = programs()
    refs, family = {}, {}
    for start, _, name, _ in functions:
        owner = "StatsDistributions" if is_distribution(start) else FAMILIES[max(n for n in FAMILIES if n <= start)]
        family[name] = owner
        refs[name] = owner + "." + ("helper" + camel(name) if name.startswith("_") else camel(name))
    assert sum(not n.startswith("_") for n in refs) == 155
    exports = []
    rendered = {}
    for owner in FAMILIES.values():
        out = [
            "package org.gbasic.migration.stdlib;", "",
            "import org.gbasic.migration.runtime.GbFunction;", "",
            "import static org.gbasic.migration.runtime.GbPrint.Missing.*;",
            "import static org.gbasic.migration.runtime.GbValues.*;",
            "import static org.gbasic.migration.stdlib.StatsSemantics.*;",
            "", "// Generated from stdlib/stats.bas by tools/migrate_stats.py.",
            f"final class {owner} {{", f"    private {owner}() {{}}", "",
        ]
        for start, end, name, args in functions:
            if family.get(name) != owner:
                continue
            body = list(words([""] * start + lines[start:end - 1]))
            out.extend(translate(name, args, body, refs))
            if not name.startswith("_"):
                method = camel(name)
                signature = ", ".join("Object " + param for param in args)
                exports.extend([f"    public static Object {method}({signature}) {{",
                                f"        return {refs[name]}(" + ", ".join(args) + ");", "    }", ""])
                if is_distribution(start):
                    types = ["double"] * len(args)
                    if name.startswith("uniform_"):
                        types = ["GbNumber"] * len(args)
                    elif name == "gamma_pdf":
                        types[-1] = "GbNumber"
                    signature = ", ".join(t + " " + a for t, a in zip(types, args))
                    params = [f"GbNumber.inexact({a})" if t == "double" else a for t, a in zip(types, args)]
                    call = f"{refs[name]}(" + ", ".join(params) + ")"
                    if name.startswith("uniform_"):
                        signature += ", IntConsumer warnings"
                        call = f"StatsSemantics.withWarnings(warnings, () -> {call})"
                    exports.extend([f"    public static Object {method}({signature}) {{",
                                    f"        return {call};", "    }", ""])
        rendered[owner] = out
    references = set(re.findall(r"\bFN_(\w+)\b", "\n".join(s for l in rendered.values() for s in l)))
    for _, _, name, args in functions:
        if name not in references:
            continue
        owner, method = refs[name].split(".")
        params = ", ".join(f"invocation.argument({i})" for i in range(len(args)))
        rendered[owner][8:8] = [
            f"    static final GbFunction FN_{name} = new GbFunction(new GbFunction.Name(\"{name}\", \"stats\"),",
            f"            {len(args)}, invocation -> {method}({params}));"
        ]
    for owner, out in rendered.items():
        pos = out.index(f"    private {owner}() {{}}") + 2
        needed = "\n".join(out[pos:])
        for name in sorted(references):
            if re.search(rf"\bFN_{name}\b", needed) and family[name] != owner:
                out.insert(7, f"import static org.gbasic.migration.stdlib.{family[name]}.FN_{name};")
        # Move callback declarations inside their class even if import lines changed.
        fields = [i for i, line in enumerate(out) if line.startswith("    static final GbFunction FN_")]
        callbacks = [line for i in fields for line in out[i:i + 2]]
        for i in reversed(fields):
            del out[i:i + 2]
        out[out.index(f"    private {owner}() {{}}") + 2:out.index(f"    private {owner}() {{}}") + 2] = callbacks
        if not callbacks:
            out.remove("import org.gbasic.migration.runtime.GbFunction;")
        (PACKAGE / (owner + ".java")).write_text("\n".join(out + ["}", ""]))
    stats = PACKAGE / "Stats.java"
    original = stats.read_text().split("    // BEGIN GENERATED STATS EXPORTS")[0].rstrip()
    if original.endswith("\n}") and "BEGIN GENERATED" not in stats.read_text():
        original = original[:-2].rstrip()
    stats.write_text(original + "\n\n    // BEGIN GENERATED STATS EXPORTS\n" + "\n".join(exports) + "}\n")
    document(lines, functions)
    generate_drivers(refs)


if __name__ == "__main__":
    generate()
