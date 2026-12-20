from pathlib import Path
import sys

root = Path("examples/automation_lab")
work = Path(sys.argv[1]).resolve()
if not work.is_dir() or work.is_relative_to(Path.cwd().resolve()):
    raise SystemExit("provide an existing scratch directory outside the checkout")

def copy(stem, dest, swaps):
    text = (root / (stem + ".bas")).read_text()
    for old, new in swaps:
        assert old in text, old
        text = text.replace(old, new, 1)
    (work / (dest + ".bas")).write_text(text, encoding="utf-8")

copy("02_explain_change", "02-probe", [
    ('  print "RUN A - a real 45% collapse planted in Northeast-2 / Outdoor"\n  report(look(4242, true))\n  print ""\n  print "RUN B - nothing planted anywhere"\n  report(look(77, false))',
     '  for each row, i in frame.to_rows(build(4242, true))\n    if contains([0, 1, 301], i) then\n      print row.revenue\n    end if\n  next')])
copy("03_what_to_do", "03-probe", [
    ('  f = investigate()', '  weigh("break even", 0 - 25000, 15000, 0.6)\n  weigh("above zero", 0 - 25001, 15000, 0.6)\n  return')])
copy("03_what_to_do", "03-overflow", [
    ('  f = investigate()\n\n', '  weigh("overflow", 9223372036854775807, 15000, 2)\n  return\n')])
copy("03_what_to_do", "03-repeat", [
    ('  f = investigate()\n\n', '  for i = 1 to 2\n    weigh("overflow", 9223372036854775807, 15000, 2)\n  next\n  return\n')])
copy("03_what_to_do", "03-subtraction", [
    ('  f = investigate()\n\n', '  weigh("overflow", 0 - 9223372036854775807 - 1, 0 - 9223372036854775807 - 1, 1)\n  weigh("overflow", -9223372036854775807, -2, 1)\n  return\n')])
copy("06_why_might_it_be", "06-no-pattern", [
    ('  f = investigate()', '  f = look(77, false)'),
    ('  w = insight.weigh(f, hs)', '  on error goto next\n  w = insight.weigh(f, hs)\n  if error then\n    print error.code\n    print error.source\n    print error.line\n    print error.column\n    print error.message\n    error.clear()\n  end if\n  return')])
with (work / "06-no-pattern.bas").open("a") as f:
    f.write("\n" + (root / "02_explain_change.bas").read_text().split("end program", 1)[1])
(work / "06-raised.bas").write_text((work / "06-no-pattern.bas").read_text()
    .replace('  on error goto next', '  on error stop'))
copy("10_two_causes_at_once", "10-caught", [
    ('    print "  " + error.message', '    print error.code\n    print error.source\n    print error.line\n    print error.column\n    print "  " + error.message')])
copy("10_two_causes_at_once", "10-raised", [
    ('  on error goto next\n  x = look(2, 3, "siblings", 200)', '  on error stop\n  x = look(2, 3, "siblings", 200)')])
copy("10_two_causes_at_once", "10-wide", [
    ('  on error goto next\n  x = look(2, 3, "siblings", 200)', '  on error stop\n  x = look(2, 2147483648, "siblings_permuted", 199)')])
copy("10_two_causes_at_once", "10-draws", [
    ('  on error goto next\n  x = look(2, 3, "siblings", 200)', '  on error stop\n  x = look(2, 3, "siblings_permuted", 199)')])
copy("09_a_seasonal_measure", "09-seasons", [
     ('  banner("RUN A", "December -> January.  Nothing is wrong.")', '  for each cat in ["Toys", "Electronics", "Apparel", "Grocery", "Home", "Outdoor"]\n    print string(seasonal_index(cat, "prior_dec")) + "/" + string(seasonal_index(cat, "jan"))\n  next\n  return')])
copy("11_a_high_cardinality_dimension", "11-probe", [
    ('  load insight\n', '  load frame\n  for each ncells in [24, 240, 1200]\n    per_cell = 12000 / ncells\n    clean = frame.to_rows(build(ncells, per_cell, 0 - 1, 1))\n    planted = frame.to_rows(build(ncells, per_cell, 0, 0.25))\n    changed = 0\n    for each row, i in clean\n      if row.revenue != planted[i].revenue then\n        changed = changed + 1\n      end if\n    next\n    print string(ncells) + "/" + string(len(clean)) + "/" + string(changed)\n  next\n  return\n')])
