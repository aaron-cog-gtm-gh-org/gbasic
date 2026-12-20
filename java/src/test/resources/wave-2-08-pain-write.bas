load finio
load finio_pain001

program main(args)
    reg = finio.registry([finio_pain001.adapter()])
    doc = finio.read_file(reg, args[0], {})
    result = finio.write_file(reg, doc, args[1])
end program
