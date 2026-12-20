' The native xml module's answers that GbXmlTest holds org.gbasic.migration.runtime.GbXml to.
' Regenerate from the repository root: GBASIC_PATH=stdlib ./gbasic java/src/test/resources/fixtures/xml/oracle.bas > java/src/test/resources/fixtures/xml/oracle.out
load xml

program main(args)
    docs = ["<?pi  data ?><!-- c --><r b='2' a=\"1\"><e/><!-- x --><f>t&amp;&lt;&gt;\"</f></r><?after?>",
            "<r xmlns='urn:d' xmlns:a='urn:a' xmlns:z='urn:unused'><a:e a:k='v&#9;&#10;&#13;' z='&quot;&lt;&amp;'>x&#13;y</a:e></r>",
            "<p:r xmlns:p='urn:p' xmlns:q='urn:q'><q:s><p:t q:at='1'/></q:s></p:r>",
            "<r><![CDATA[a<b&c]]>  <s>  </s></r>"]
    for each d in docs
        print "C14N " + xml.canonicalize(d, {})
    next
    signed = "<e:Env xmlns:e='urn:e' xmlns:u='urn:u'><e:B u:Id='b1'><m:x xmlns:m='urn:m'>1</m:x></e:B><e:H ID='h1'><m:y xmlns:m='urn:m' xmlns:e='urn:e'/></e:H></e:Env>"
    print "ID " + xml.canonicalize(signed, { id: "b1", id_attribute: "{urn:u}Id" })
    print "IDATTR " + xml.canonicalize(signed, { id: "h1" })
    print "INSIDE " + xml.canonicalize(signed, { id: "h1", element: "y", namespace: "urn:m" })
    print "ELEMENT " + xml.canonicalize(signed, { element: "x", namespace: "urn:m" })
    print "ELEMENTBARE " + xml.canonicalize(signed, { element: "y" })
    on error goto next
    tries = [["<r/>", { nope: "x" }], ["<r/>", { id: "" }], ["<r/>", { namespace: "urn:x" }], ["<r/>", { id_attribute: "ID" }],
             ["<!DOCTYPE r [<!ENTITY e 'x'>]><r>&e;</r>", {}], ["<r><a u:Id='x' xmlns:u='urn:u'/><b Id='x'/></r>", { id: "x" }],
             ["<r><a/><a/></r>", { element: "a" }], ["<r/>", { element: "a" }], ["<r>", {}], ["<r a='1' a='2'/>", {}]]
    for each t in tries
        x = xml.canonicalize(t[0], t[1])
        print "REFUSED " + error.message
        error.clear()
    next
    print "PARSE " + json_encode(xml.parse("<r a='1'>  <s> x </s>\n  <t/> tail <u>  </u></r>"))
    print "KEEP " + json_encode(xml.parse("<r a='1'>  <s> x </s>\n  <t/></r>", { keep_space: true }))
    print "NS " + json_encode(xml.parse("<p:r xmlns:p='urn:p' xmlns='urn:d'><s p:k='v'/></p:r>"))
    print "ENCODE " + xml.encode(xml.parse("<r a='&lt;&quot;&amp;'>a &amp; b &lt; c &gt; \"q\"<e/><f>x</f></r>"))
    x = xml.parse("<r><a></r>")
    print "REFUSED " + error.message
    error.clear()
    x = xml.parse("<!DOCTYPE r SYSTEM 'file:///etc/passwd'><r/>")
    print "REFUSED " + error.message
    error.clear()
    x = xml.parse("")
    print "REFUSED " + error.message
    error.clear()
end program
