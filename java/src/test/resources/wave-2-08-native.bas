load scoring
load decision
load insight
load frame
load reasoning

function price_star(b)
    if b >= -1 then
        return unknown
    end if
    return 10.0 * b / (1 + b)
end function

print scoring.auc([9223372036854775806, 9223372036854775807], [1, 0])
print scoring.bin_numeric([0.99999999999999999, 1.00000000000000001], [1, 0], [1])
print scoring.psi([2147483648, 2147483649], [2147483648, 2147483649])
print scoring.psi([9223372036854775807, 1], [9223372036854775807, 1])

print decision.quantity({parameter: {estimate: -2, low: -3, high: -1.5}, map: price_star, model: "price"})
print decision.quantity({parameter: {estimate: -2, low: -3, high: -1}, map: price_star, model: "price"})

rows = []
deltas = [-40, 1, 2, 3, 4]
for i = 0 to 4
    append(rows, {cell: string(i), p: "old", v: 100, other: 50})
    append(rows, {cell: string(i), p: "new", v: 100 + deltas[i], other: 50 + deltas[i]})
next
df = frame.from_rows(rows)
spec = {measure: "v", period: "p", baseline: "old", current: "new", dimensions: ["cell"],
        comparison: "period_over_period", null: "siblings", associations: ["other"]}
f = insight.explain_change(df, spec)
print f["observation"]
print f["search"]
print f["strength"]
print f["associations"]
h1 = reasoning.hypothesis({name: "first", predicts: {cell: "0"}, discriminator: "test one"})
h2 = reasoning.hypothesis({name: "second", predicts: {cell: "0"}, discriminator: "test two"})
print insight.weigh(f, [h1, h2])
spec["null"] = "siblings_permuted"
spec["max_causes"] = 2
print insight.explain_change(df, spec)["strength"]
