load scoring
load decision
load insight
load frame
load finio
load finio_pain001

function id(x)
    return x
end function

function limited(x)
    if x > 1 then
        return unknown
    end if
    return x
end function

function broken_round(x)
    if x > 0 then
        return unknown
    end if
    return "bad"
end function

function combine(x,y)
    for each k in keys(y)
        x[k] = y[k]
    next
    return x
end function

function make_frame(n)
    rows = []
    deltas = [-40,1,2,3,4]
    for i = 0 to n - 1
        append(rows,{cell:string(i),p:"old",v:100})
        append(rows,{cell:string(i),p:"new",v:100+deltas[i]})
    next
    return frame.from_rows(rows)
end function

program main(args)
    ev = {kind:"prior_action",controlled:true,effect:1,about:{measure:"v",intervention:"a"}}
    ev2 = combine(ev,{about:{measure:"other",intervention:"a"}})
    ev3 = combine(ev,{about:{measure:"v",intervention:"b"}})
    ctx = {authority:{spend_limit:5}}
    opts = [{name:"action",cost:0,recovers:1}]
    df = make_frame(5)
    s = {measure:"v",period:"p",baseline:"old",current:"new",dimensions:["cell"],comparison:"period_over_period",null:"siblings"}
    f = insight.explain_change(df,s)
    if args[0] = "scoring.38" then
        print scoring.woe_table([{goods:1,bads:1,n:2}], {orientation:"invalid"})
    end if
    if args[0] = "scoring.50" then
        print scoring.auc([],[])
    end if
    if args[0] = "scoring.61" then
        print scoring.auc([1,2],[0,2])
    end if
    if args[0] = "scoring.66" then
        print scoring.auc([1,2],[0,0])
    end if
    if args[0] = "scoring.86" then
        print scoring.bin_numeric([1],[0,1],[])
    end if
    if args[0] = "scoring.91" then
        print scoring.bin_numeric([1,2],[0,1],[])
    end if
    if args[0] = "scoring.95" then
        print scoring.bin_numeric([1,2],[0,1],[2,1])
    end if
    if args[0] = "scoring.94" then
        print scoring.bin_numeric([1,2],[0,1],[2,{}])
    end if
    if args[0] = "scoring.121" then
        print scoring.bin_numeric([{},2],[0,1],[1])
    end if
    if args[0] = "scoring.134" then
        print scoring.bin_categorical([1],[0,1],[])
    end if
    if args[0] = "scoring.139" then
        print scoring.bin_categorical([1,2],[0,1],[])
    end if
    if args[0] = "scoring.144" then
        print scoring.bin_categorical([1,2],[0,1],[{}])
    end if
    if args[0] = "scoring.147" then
        print scoring.bin_categorical([1,2],[0,1],[{label:"a",values:[1]},{label:"a",values:[2]}])
    end if
    if args[0] = "scoring.162" then
        print scoring.bin_categorical([1,2],[0,1],[{label:"a",values:[1]}])
    end if
    if args[0] = "scoring.209" then
        print scoring.woe_table([],{})
    end if
    if args[0] = "scoring.212" then
        print scoring.woe_table([{}],0)
    end if
    if args[0] = "scoring.216" then
        print scoring.woe_table([{}],{})
    end if
    if args[0] = "scoring.226" then
        print scoring.woe_table([{}],{orientation:"good_bad",smoothing:-1})
    end if
    if args[0] = "scoring.236" then
        print scoring.woe_table([{goods:0,bads:1,n:1}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.250" then
        print scoring.woe_table([{label:"a",goods:0,bads:1,n:1},{label:"b",goods:1,bads:0,n:1}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.267" then
        print scoring.woe_table([{label:"a",goods:1,bads:1,n:0}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.281" then
        print scoring.woe_of({rows:[]},"absent")
    end if
    if args[0] = "scoring.299" then
        print scoring.auc([1],[0,1])
    end if
    if args[0] = "scoring.328" then
        print scoring.auc([{},1],[0,1])
    end if
    if args[0] = "scoring.360" then
        print scoring.ks([1],[0,1])
    end if
    if args[0] = "scoring.370" then
        print scoring.ks([{},1],[0,1])
    end if
    if args[0] = "scoring.403" then
        print scoring.scaling(0)
    end if
    if args[0] = "scoring.407" then
        print scoring.scaling({})
    end if
    if args[0] = "scoring.412" then
        print scoring.scaling({base_score:1,base_odds:0,pdo:0})
    end if
    if args[0] = "scoring.415" then
        print scoring.scaling({base_score:1,base_odds:2,pdo:0})
    end if
    if args[0] = "scoring.430" then
        print scoring.log_odds_of({offset:0,factor:1e-400},1)
    end if
    if args[0] = "scoring.440" then
        print scoring.psi([1],[])
    end if
    if args[0] = "scoring.450" then
        print scoring.psi([0],[1])
    end if
    if args[0] = "scoring.458" then
        print scoring.psi([0,1],[1,1])
    end if
    if args[0] = "decision.50" then
        print decision.calibrate(0)
    end if
    if args[0] = "decision.54" then
        print decision.calibrate([{}])
    end if
    if args[0] = "decision.63" then
        print decision.calibrate([{kind:"other"},{}])
    end if
    if args[0] = "decision.62" then
        print decision.calibrate([{},{}])
    end if
    if args[0] = "decision.67" then
        print decision.calibrate([{kind:"prior_action",controlled:false},{}])
    end if
    if args[0] = "decision.66" then
        print decision.calibrate([{kind:"prior_action"},{}])
    end if
    if args[0] = "decision.72" then
        print decision.calibrate([{kind:"prior_action",controlled:true},{}])
    end if
    if args[0] = "decision.88" then
        print decision.calibrate([{kind:"prior_action",controlled:true,effect:1},{}])
    end if
    if args[0] = "decision.96" then
        print decision.calibrate([ev,ev2])
    end if
    if args[0] = "decision.103" then
        print decision.calibrate([ev,ev3])
    end if
    if args[0] = "decision.129" then
        print decision.evaluate({}, {}, [], {})
    end if
    if args[0] = "decision.133" then
        print decision.evaluate(f,ctx,[],{})
    end if
    if args[0] = "decision.136" then
        print decision.evaluate(f,ctx,opts,0)
    end if
    if args[0] = "decision.140" then
        print decision.evaluate(f,{},opts,{})
    end if
    if args[0] = "decision.159" then
        print decision.evaluate(f,ctx,opts,{})
    end if
    if args[0] = "decision.165" then
        print decision.evaluate(f,ctx,opts,{sizing:"invalid"})
    end if
    if args[0] = "decision.170" then
        print decision.evaluate(f,ctx,opts,{sizing:"aggregate"})
    end if
    if args[0] = "decision.182" then
        print decision.evaluate(f,ctx,[{}],{})
    end if
    if args[0] = "decision.219" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell",calibration:{}})
    end if
    if args[0] = "decision.224" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell",calibration:{low:1,high:2,estimate:0}})
    end if
    if args[0] = "decision.239" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell"})
    end if
    if args[0] = "decision.246" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell",sensitivity_range:[2,3]})
    end if
    if args[0] = "decision.294" then
        print decision.evaluate(f,ctx,[{name:"action",cost:2000000000000,recovers:0}],{sizing:"leading_cell",sensitivity_range:[0,2]})
    end if
    if args[0] = "decision.372" then
        print decision.quantity(0)
    end if
    if args[0] = "decision.376" then
        print decision.quantity({})
    end if
    if args[0] = "decision.385" then
        print decision.quantity({parameter:{},map:id,model:"m"})
    end if
    if args[0] = "decision.392" then
        print decision.quantity({parameter:{estimate:0,low:1,high:0},map:id,model:"m"})
    end if
    if args[0] = "decision.405" then
        print decision.quantity({parameter:{estimate:0,low:0,high:1},map:0,model:"m"})
    end if
    if args[0] = "decision.436" then
        print decision.quantity({parameter:{estimate:2,low:0,high:1},map:limited,model:"m"})
    end if
    if args[0] = "decision.443" then
        print decision.quantity({parameter:{estimate:1,low:1e-300,high:1e300},map:id,model:"m"})
    end if
    if args[0] = "insight.38" then
        print insight.explain_change(df,0)
    end if
    if args[0] = "insight.48" then
        print insight.explain_change(df,combine(s,{null:unknown}))
    end if
    if args[0] = "insight.56" then
        print insight.explain_change(df,combine(s,{comparison:unknown}))
    end if
    if args[0] = "insight.62" then
        print insight.explain_change(df,{})
    end if
    if args[0] = "insight.66" then
        print insight.explain_change(df,combine(s,{comparison:"invalid"}))
    end if
    if args[0] = "insight.73" then
        print insight.explain_change(df,combine(s,{null:"invalid"}))
    end if
    if args[0] = "insight.79" then
        print insight.explain_change(df,combine(s,{dimensions:[]}))
    end if
    if args[0] = "insight.84" then
        print insight.explain_change(frame.from_rows([]),s)
    end if
    if args[0] = "insight.89" then
        print insight.explain_change(df,combine(s,{dimensions:["missing"]}))
    end if
    if args[0] = "insight.95" then
        print insight.explain_change(df,combine(s,{measure:"missing"}))
    end if
    if args[0] = "insight.104" then
        print insight.explain_change(df,combine(s,{associations:["missing"]}))
    end if
    if args[0] = "insight.114" then
        print insight.explain_change(make_frame(1),s)
    end if
    if args[0] = "insight.155" then
        print insight.explain_change(df,combine(s,{alpha:0}))
    end if
    if args[0] = "insight.177" then
        print insight.explain_change(make_frame(2),s)
    end if
    if args[0] = "insight.219" then
        print insight.explain_change(df,combine(s,{repetitions:1.00000000000000001}))
    end if
    if args[0] = "insight.230" then
        print insight.explain_change(df,combine(s,{max_causes:1.99999999999999999}))
    end if
    if args[0] = "insight.235" then
        print insight.explain_change(df,combine(s,{max_causes:9223372036854775808}))
    end if
    if args[0] = "insight.250" then
        print insight.explain_change(df,combine(s,{max_causes:2}))
    end if
    if args[0] = "insight.278" then
        print insight.explain_change(df,combine(s,{null:"siblings_permuted",draws:199}))
    end if
    if args[0] = "insight.562" then
        print insight.weigh({},[])
    end if
    if args[0] = "insight.565" then
        print insight.weigh(f,[])
    end if
    if args[0] = "insight.575" then
        print insight.weigh({contributors:[{clears:false}],search:{dimensions:["cell"]}},[{}])
    end if
    if args[0] = "insight.584" then
        print insight.weigh(f,[{}])
    end if
    if args[0] = "insight.682" then
        print insight.weigh(f,[{predicts:{missing:"0"},discriminator:"test"}])
    end if
    if args[0] = "insight.1040" then
        print insight.explain_change(df,combine(s,{null:"siblings_permuted",permute_seed:0.5}))
    end if
    if args[0] = "finio_pain001.449" then
        print finio_pain001.write_doc(finio.read_file(finio.registry([finio_pain001.adapter()]),"tests/finio/pain/wrong_currency.xml",{}))
    end if
    if args[0] = "finio_pain001.251" or args[0] = "finio_pain001.188" then
        tx = "<CdtTrfTxInf><Amt><InstdAmt Ccy="+chr(34)+"EUR"+chr(34)+">4611686018427.387904</InstdAmt></Amt></CdtTrfTxInf>"
        if args[0] = "finio_pain001.251" then
            blocks = "<PmtInf>"+tx+tx+"</PmtInf>"
        else
            blocks = "<PmtInf>"+tx+"</PmtInf><PmtInf>"+tx+"</PmtInf>"
        end if
        src = {text:"<Document><CstmrCdtTrfInitn>"+blocks+"</CstmrCdtTrfInitn></Document>"}
        print finio_pain001.validate_doc(finio_pain001.read_source(src,"pain.001.001.03"))
    end if
    if args[0] = "scoring.woe-overflow" then
        print scoring.woe_table([{label:"x",goods:9223372036854775807,bads:9223372036854775807,n:2}],{orientation:"good_bad",smoothing:1})
        print scoring.woe_table([{label:"x",goods:9223372036854775806,bads:9223372036854775806,n:2},{label:"y",goods:2,bads:2,n:4}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.points-overflow" then
        print scoring.points_of({offset:0,factor:9223372036854775807},2)
        print scoring.points_of({offset:9223372036854775807,factor:1},1)
        print scoring.log_odds_of({offset:-1,factor:2},9223372036854775807)
    end if
    if args[0] = "decision.benefit-overflow" then
        print decision.evaluate(f,ctx,[{name:"action",cost:0,recovers:9223372036854775807}],{sizing:"leading_cell",sensitivity_range:[1,1]}).expected_value
    end if
    if args[0] = "decision.ev-overflow" then
        print decision.evaluate(f,ctx,[{name:"action",cost:-1,benefit:9223372036854775807}],{}).expected_value
    end if
    if args[0] = "decision.quantity-overflow" then
        print decision.quantity({parameter:{estimate:1,low:1,high:9223372036854775807},map:id,model:"m"})
    end if
    if args[0] = "insight.wide-repetitions" then
        print insight.explain_change(df,combine(s,{repetitions:9223372036854775807})).search
    end if
    if args[0] = "insight.insufficient-wide-draws" then
        print insight.explain_change(df,combine(s,{null:"siblings_permuted",repetitions:9223372036854775807,draws:2147483648})).search
    end if
    if args[0] = "insight.wide-changes" then
        rows = [{cell:"a",p:"old",v:-1},{cell:"a",p:"new",v:9223372036854775807},{cell:"b",p:"new",v:4000000000},{cell:"c",p:"new",v:1},{cell:"d",p:"new",v:2}]
        print insight.explain_change(frame.from_rows(rows),s).observation
    end if
    if args[0] = "insight.square" then
        rows = [{cell:"a",p:"new",v:4000000000},{cell:"b",p:"new",v:1},{cell:"c",p:"new",v:2},{cell:"d",p:"new",v:3}]
        print insight.explain_change(frame.from_rows(rows),s).strength
    end if
    if args[0] = "boundary.scoring" then
        print scoring.bin_numeric([0.99999999999999999,1.00000000000000001,0.99999999999999999e0], [0,1,0], [1])
        print scoring.auc([9223372036854775807,9223372036854775808,9223372036854775809], [0,1,0])
        print scoring.psi([2147483647,2147483648,2147483649],[2147483647,2147483648,2147483649])
    end if
    if args[0] = "warnings.dedup" then
        for i = 1 to 2
            print scoring.points_of({offset:0,factor:9223372036854775807},2)
            print scoring.points_of({offset:9223372036854775807,factor:1},1)
            print decision.evaluate(f,ctx,[{name:"action",cost:-1,benefit:9223372036854775807}],{}).expected_value
            rows = [{cell:"a",p:"new",v:4000000000},{cell:"b",p:"new",v:1},{cell:"c",p:"new",v:2},{cell:"d",p:"new",v:3}]
            print insight.explain_change(frame.from_rows(rows),s).strength
        next
    end if
    if args[0] = "scoring.bad-goods" then
        print scoring.woe_table([{label:"x",goods:"bad",bads:1,n:2}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.bad-bads" then
        print scoring.woe_table([{label:"x",goods:1,n:2}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.bad-pdo" then
        print scoring.scaling({base_score:1,base_odds:2,pdo:"bad"})
    end if
    if args[0] = "scoring.bad-score" then
        print scoring.scaling({base_score:"bad",base_odds:2,pdo:1})
    end if
    if args[0] = "scoring.bad-factor" then
        print scoring.points_of({offset:0,factor:"bad"},1)
    end if
    if args[0] = "scoring.bad-offset" then
        print scoring.points_of({offset:"bad",factor:1},1)
    end if
    if args[0] = "scoring.bad-divisor" then
        print scoring.log_odds_of({offset:0,factor:"bad"},1)
    end if
    if args[0] = "scoring.bad-points" then
        print scoring.log_odds_of({offset:0,factor:1},"bad")
    end if
    if args[0] = "scoring.psi-overflow" then
        print scoring.psi([9223372036854775807,2],[9223372036854775807,2])
    end if
    if args[0] = "scoring.woe-underflow" then
        print scoring.woe_table([{label:"x",goods:1,bads:1e-300,n:2},{label:"y",goods:1,bads:1e300,n:2}],{orientation:"good_bad"})
    end if
    if args[0] = "decision.sweep-overflow" then
        print decision.evaluate(f,ctx,[{name:"action",cost:-1,benefit:9223372036854775807},{name:"recovery",cost:0,recovers:1}],{sizing:"leading_cell",sensitivity_range:[0,9223372036854775807]}).expected_value
    end if
    if args[0] = "decision.quantity-span" then
        print decision.quantity({parameter:{estimate:0,low:-1,high:9223372036854775807},map:id,model:"m"}).recommended
    end if
    if args[0] = "insight.shuffle-wide" then
        print insight.explain_change(df,combine(s,{null:"siblings_permuted",permute_seed:9223372036854775807})).search
    end if
    if args[0] = "insight.bad-baseline" then
        print insight.explain_change(frame.from_rows([{cell:"a",p:"old",v:{bad:1}}]),s)
    end if
    if args[0] = "insight.bad-current" then
        print insight.explain_change(frame.from_rows([{cell:"a",p:"new",v:{bad:1}}]),s)
    end if
    if args[0] = "scoring.bad-odds" then
        print scoring.scaling({base_score:1,base_odds:"bad",pdo:1})
    end if
    if args[0] = "decision.bad-limit" then
        print decision.evaluate(f,{authority:{spend_limit:"bad"}},[{name:"action",cost:0,benefit:1}],{})
    end if
    if args[0] = "finio_pain001.empty-source" then
        print finio_pain001.read_source({text:""},"pain.001.001.03")
    end if
    if args[0] = "decision.bad-effect" then
        print decision.calibrate([combine(ev,{effect:"bad"}),ev])
    end if
    if args[0] = "decision.bad-estimate" then
        print decision.quantity({parameter:{estimate:"bad",low:0,high:1},map:limited,model:"m"})
    end if
    if args[0] = "insight.bad-draws" then
        print insight.explain_change(df,combine(s,{null:"siblings_permuted",draws:"bad"}))
    end if
    if args[0] = "insight.bad-seed" then
        print insight.explain_change(df,combine(s,{null:"siblings_permuted",permute_seed:{bad:1}}))
    end if
    if args[0] = "scoring.woe-log-zero" then
        print scoring.woe_table([{label:"x",goods:1e-300,bads:1,n:2},{label:"y",goods:1e300,bads:1,n:2}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.odds-not-number" then
        print scoring.scaling({base_score:1,base_odds:true,pdo:1})
    end if
    if args[0] = "scoring.psi-log-zero" then
        print scoring.psi([1e300,1e300],[1e-100,1e223])
    end if
    if args[0] = "finio_pain001.bad-source" then
        print finio_pain001.read_source({text:"<Open>"},"pain.001.001.03")
    end if
    if args[0] = "insight.even-median" then
        rows = [{cell:"a",p:"old",v:9223372036854775807},{cell:"b",p:"old",v:9223372036854775807},{cell:"c",p:"old",v:9223372036854775807},{cell:"d",p:"old",v:9223372036854775807}]
        result = insight.explain_change(frame.from_rows(rows),s)
        print result.search.detectable.typical_cell
    end if
    if args[0] = "insight.baseline-overflow" then
        rows = [{cell:"a",p:"old",v:9223372036854775807},{cell:"a",p:"old",v:1}]
        print insight.explain_change(frame.from_rows(rows),s)
    end if
    if args[0] = "insight.current-overflow" then
        rows = [{cell:"a",p:"new",v:9223372036854775807},{cell:"a",p:"new",v:1}]
        print insight.explain_change(frame.from_rows(rows),s)
    end if
    if args[0] = "decision.bad-round-point" then
        print decision.quantity({parameter:{estimate:0,low:0,high:1},map:broken_round,model:"m"})
    end if
    if args[0] = "scoring.psi-record-expected" then
        print scoring.psi([{bad:1}],[1])
    end if
    if args[0] = "scoring.psi-record-actual" then
        print scoring.psi([1],[{bad:1}])
    end if
    if args[0] = "scoring.psi-string-expected" then
        print scoring.psi(["1"],[1])
    end if
    if args[0] = "scoring.psi-string-actual" then
        print scoring.psi([1],["1"])
    end if
    if args[0] = "scoring.missing-offset" then
        print scoring.points_of({factor:1},1)
    end if
    if args[0] = "scoring.missing-factor" then
        print scoring.points_of({offset:1},1)
    end if
    if args[0] = "scoring.missing-inverse-offset" then
        print scoring.log_odds_of({factor:1},1)
    end if
    if args[0] = "scoring.missing-inverse-factor" then
        print scoring.log_odds_of({offset:1},1)
    end if
    if args[0] = "scoring.missing-bin-goods" then
        print scoring.woe_table([{bads:1,n:1}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.missing-bin-n" then
        print scoring.woe_table([{label:"x",goods:1,bads:1}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.missing-bin-label" then
        print scoring.woe_table([{goods:1,bads:1,n:2}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.bad-bin-rate" then
        print scoring.woe_table([{label:"x",goods:1,bads:1,n:"bad"}],{orientation:"good_bad"})
    end if
    if args[0] = "decision.bad-interval" then
        print decision.quantity({parameter:{estimate:0,low:"bad",high:1},map:id,model:"m"})
    end if
    if args[0] = "decision.bad-range-low" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell",sensitivity_range:["bad",1]})
    end if
    if args[0] = "decision.bad-range-high" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell",sensitivity_range:[0,"bad"]})
    end if
    if args[0] = "insight.bad-assoc-baseline" then
        print insight.explain_change(frame.from_rows([{cell:"a",p:"old",v:1,assoc:{bad:1}}]),combine(s,{associations:["assoc"]}))
    end if
    if args[0] = "insight.bad-assoc-current" then
        print insight.explain_change(frame.from_rows([{cell:"a",p:"new",v:1,assoc:{bad:1}}]),combine(s,{associations:["assoc"]}))
    end if
    if args[0] = "scoring.unknown-points" then
        print scoring.log_odds_of({offset:0,factor:1},unknown)
    end if
    if args[0] = "decision.unknown-benefit-cost" then
        print decision.evaluate(f,ctx,[{name:"x",cost:{bad:1},benefit:1}],{})
    end if
    if args[0] = "scoring.array-order" then
        print scoring.bin_numeric([1,2],[0,1],[1,[]])
    end if
    if args[0] = "scoring.function-order" then
        print scoring.bin_numeric([1,2],[0,1],[1,id])
    end if
    if args[0] = "scoring.unknown-order" then
        print scoring.bin_numeric([1,2],[0,1],[1,unknown])
    end if
    if args[0] = "scoring.missing-empty-label" then
        print scoring.woe_table([{goods:0,bads:1,n:1},{label:"y",goods:1,bads:1,n:2}],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.woe-wrong-bin" then
        print scoring.woe_table([3],{orientation:"good_bad"})
    end if
    if args[0] = "scoring.woe-string-bads" then
        print scoring.woe_table([{label:"x",goods:1,bads:"bad",n:2}],{orientation:"good_bad"})
    end if
    if args[0] = "decision.bad-recovers" then
        print decision.evaluate(f,ctx,[{name:"x",cost:0,recovers:"bad"}],{sizing:"leading_cell",sensitivity_range:[0,1]})
    end if
    if args[0] = "decision.bad-materiality" then
        print decision.evaluate(f,combine(ctx,{thresholds:{v:"bad"}}),[{name:"x",cost:0,benefit:1}],{})
    end if
    if args[0] = "decision.bad-cal-low" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell",calibration:{estimate:1,low:"bad",high:1}})
    end if
    if args[0] = "decision.bad-cal-high" then
        print decision.evaluate(f,ctx,opts,{sizing:"leading_cell",calibration:{estimate:1,low:0,high:"bad"}})
    end if
    if args[0] = "insight.bad-associations" then
        print insight.explain_change(df,combine(s,{associations:8}))
    end if
    if args[0] = "insight.string-baseline" then
        print insight.explain_change(frame.from_rows([{cell:"a",p:"old",v:"bad"},{cell:"b",p:"old",v:1}]),s)
    end if
    if args[0] = "insight.string-current" then
        print insight.explain_change(frame.from_rows([{cell:"a",p:"new",v:"bad"},{cell:"b",p:"old",v:1}]),s)
    end if
    if args[0] = "finio_pain001.bad-closing-tag" then
        print finio_pain001.read_source({text:"<Open></Wrong>"},"pain.001.001.03")
    end if
    if args[0] = "finio_pain001.blank-source" then
        print finio_pain001.read_source({text:" "},"pain.001.001.03")
    end if
    if args[0] = "decision.model-mixed-order" then
        print decision.quantity({parameter:{estimate:0,low:0,high:1},map:mixed_model,model:"m"})
    end if
    if args[0] = "decision.model-nonnumeric-range" then
        print decision.quantity({parameter:{estimate:0,low:0,high:1},map:string_model,model:"m"})
    end if
    if args[0] = "decision.quantity-underflow-denominator" then
        print decision.quantity({parameter:{estimate:0,low:-1,high:1e-400},map:id,model:"m"})
    end if
    if args[0] = "insight.string-assoc" then
        rows = [{cell:"a",p:"old",v:1,assoc:"bad"},{cell:"b",p:"old",v:1,assoc:1},{cell:"c",p:"old",v:1,assoc:1},{cell:"d",p:"old",v:1,assoc:1}]
        print insight.explain_change(frame.from_rows(rows),combine(s,{associations:["assoc"]}))
    end if
    if args[0] = "insight.net-overflow" then
        print insight.explain_change(frame.from_rows([{cell:"a",p:"old",v:-1},{cell:"b",p:"new",v:9223372036854775807}]),s)
    end if
    if args[0] = "insight.private-bit" then
        print insight._bit({bad:1},2,3)
    end if
    if args[0] = "decision.private-sweep" then
        print decision._sweep(opts,ctx.authority,0,["bad",1],"action")
    end if
    if args[0] = "finio_pain001.extra-root" then
        print finio_pain001.read_source({text:"<A/><B/>"},"pain.001.001.03")
    end if
    if args[0] = "finio.fixed" then
        print finio.read_text(finio.registry([finio_pain001.adapter()]),"",{adapter:"iso20022.pain001",framing:"fixed"})
    end if
    if args[0] = "finio.terminated" then
        print finio.read_text(finio.registry([finio_pain001.adapter()]),"",{adapter:"iso20022.pain001",framing:"terminated"})
    end if
    if args[0] = "finio.framing" then
        print finio.read_text(finio.registry([finio_pain001.adapter()]),"",{adapter:"iso20022.pain001",framing:"bad"})
    end if
    if args[0] = "finio.option" then
        print finio.read_text(finio.registry([finio_pain001.adapter()]),"",{bad:1})
    end if
    if args[0] = "finio.adapter" then
        print finio.read_text(finio.registry([finio_pain001.adapter()]),"",{adapter:"bad"})
    end if
    if args[0] = "finio.revision" then
        print finio.read_text(finio.registry([finio_pain001.adapter()]),"",{adapter:"iso20022.pain001",revision:"bad"})
    end if
    if args[0] = "finio_pain001.bad-markup" then
        print finio_pain001.read_source({text:"<a &>"},"pain.001.001.03")
    end if
end program

function mixed_model(x)
    if x > 0 then
        return "bad"
    end if
    return 1
end function

function string_model(x)
    return "bad"
end function
