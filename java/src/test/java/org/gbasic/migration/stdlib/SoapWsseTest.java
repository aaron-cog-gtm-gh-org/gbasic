package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.xml.XMLConstants;
import javax.xml.crypto.dsig.XMLSignature;
import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.dom.DOMValidateContext;
import javax.xml.parsers.DocumentBuilderFactory;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.GbSoapXml;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * tests/soap/wsse_test.bas against the native run's stdout. The client's
 * signing keys are made per run by the JDK's keytool (none is kept); a
 * signed request is held to the JDK's own XML Signature validator, which
 * the native run held to xmlsec. Signed answers are the native run's,
 * read at the time they were recorded (fixtures/soap/clock.txt).
 */
class SoapWsseTest {
    private static final String WSSE = "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd";
    private static final String WSU = "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd";
    private static final Set<String> LOOSE = Set.of("/raw?case=fresh", "/raw?case=sign");

    @TempDir
    static Path keys;
    static RSAPrivateKey clientKey;
    static String clientKeyPem;
    static X509Certificate clientCert;
    static String clientCertPem;
    static String otherKeyPem;

    private final List<String> out = new ArrayList<>();
    private int checks;
    private int bad;

    @BeforeAll
    static void makeKeys() throws Exception {
        KeyStore.PrivateKeyEntry c = keyPair("client");
        clientKey = (RSAPrivateKey) c.getPrivateKey();
        clientKeyPem = pem("PRIVATE KEY", clientKey.getEncoded());
        clientCert = (X509Certificate) c.getCertificate();
        clientCertPem = pem("CERTIFICATE", clientCert.getEncoded());
        otherKeyPem = pem("PRIVATE KEY", keyPair("other").getPrivateKey().getEncoded());
    }

    private static KeyStore.PrivateKeyEntry keyPair(String who) throws Exception {
        Path store = keys.resolve(who + ".p12");
        char[] pass = ("per-run-" + who).toCharArray();
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "keytool").toString(), "-genkeypair",
                "-alias", who, "-keyalg", "RSA", "-keysize", "2048", "-validity", "2", "-dname", "CN=" + who,
                "-keystore", store.toString(), "-storetype", "PKCS12", "-storepass", new String(pass), "-keypass", new String(pass))
                .redirectErrorStream(true).start();
        p.getInputStream().readAllBytes();
        assertTrue(p.waitFor(60, TimeUnit.SECONDS) && p.exitValue() == 0, "keytool made no key");
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(store)) {
            ks.load(in, pass);
        }
        return (KeyStore.PrivateKeyEntry) ks.getEntry(who, new KeyStore.PasswordProtection(pass));
    }

    private static String pem(String type, byte[] der) {
        return "-----BEGIN " + type + "-----\n" + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(der) + "\n-----END " + type + "-----\n";
    }

    private void check(String what, Object got, Object want) {
        checks++;
        if (Objects.equals(String.valueOf(got), String.valueOf(want))) {
            out.add("ok   " + what);
        } else {
            bad++;
            out.add("MISMATCH " + what + ": got " + got + ", want " + want);
        }
    }

    private void said(String what, Supplier<Object> f, String words) {
        checks++;
        try {
            f.get();
            bad++;
            out.add("MISMATCH " + what + ": nothing was raised");
        } catch (GbError e) {
            if (e.getMessage().equals(words) || (words.endsWith("expired at ") && e.getMessage().startsWith(words))) {
                out.add("ok   " + what);
            } else {
                bad++;
                out.add("MISMATCH " + what + ": got " + e.getMessage());
            }
        }
    }

    private static Map<String, Object> rec(Object... kv) {
        return GbValues.record(kv);
    }

    private static String nonceOf(String sent) {
        int at = sent.indexOf("<wsse:Nonce");
        return sent.substring(at, Math.min(sent.length(), at + 200));
    }

    @Test
    void wsseTestMatchesTheNativeRun() throws Exception {
        SoapReplay replay = new SoapReplay(LOOSE);
        Soap soap = replay.soap();
        String base = SoapReplay.BASE;
        String wsdl = base + "/soap11?wsdl";
        String scert = Files.readString(SoapReplay.FIXTURES.resolve("service.pem"), StandardCharsets.UTF_8);
        GbDateTime when = GbDateTime.utc(Instant.parse("2027-01-02T03:04:05Z"));
        Map<String, Object> add12 = rec("a", GbValues.num(1), "b", GbValues.num(2));

        out.add("-- UsernameToken, held to zeep's by the runner");
        for (String kind : List.of("text", "digest")) {
            Soap.Service s = soap.service(wsdl, rec("endpoint", base + "/raw?case=token_" + kind, "security", rec("username", "acme",
                    "password", "s3 <cret>", "password_type", kind, "fixed_nonce", "0123456789abcdef", "fixed_created", when)));
            s.call("add", add12);
            String sent = replay.sentBody("/raw?case=token_" + kind);
            out.add("TOKEN " + kind + " " + GbSoapXml.canonicalize(sent, rec("element", "UsernameToken", "namespace", WSSE)));
            check("the header must be understood (" + kind + ")", sent.contains("<wsse:Security xmlns:wsse=\"" + WSSE
                    + "\" xmlns:wsu=\"" + WSU + "\" soap:mustUnderstand=\"1\">"), true);
            check("no Timestamp unless asked, when nothing is signed (" + kind + ")", sent.contains("Timestamp"), false);
        }
        Soap.Service fresh = soap.service(wsdl, rec("endpoint", base + "/raw?case=fresh", "security",
                rec("username", "acme", "password", "pw", "password_type", "digest")));
        fresh.call("add", add12);
        String first = replay.sentBody("/raw?case=fresh");
        fresh.call("add", add12);
        String second = replay.sentBody("/raw?case=fresh");
        check("a fresh nonce each call", !nonceOf(first).equals(nonceOf(second)), true);
        out.add("DIGEST fresh pw");

        out.add("-- a Timestamp");
        Soap.Service st = soap.service(base + "/soap12?wsdl", rec("endpoint", base + "/raw?case=stamp", "security",
                rec("timestamp", GbValues.num(90), "fixed_created", when)));
        st.call("add", add12);
        String sent = replay.sentBody("/raw?case=stamp");
        check("Created and Expires, 90 seconds apart", sent.contains("<wsu:Timestamp wsu:Id=\"TS-1\"><wsu:Created>2027-01-02T03:04:05Z"
                + "</wsu:Created><wsu:Expires>2027-01-02T03:05:35Z</wsu:Expires></wsu:Timestamp>"), true);
        check("SOAP 1.2 says mustUnderstand=\"true\"", sent.contains("soap:mustUnderstand=\"true\""), true);

        out.add("-- signed requests, verified by xmlsec in the runner");
        List<Object[]> cases = List.of(
                new Object[] {"sign256", rec("sign", rec("key", clientKeyPem, "certificate", clientCertPem))},
                new Object[] {"sign512", rec("sign", rec("key", Soap.rsaFromPem(clientKeyPem), "certificate", clientCertPem,
                        "digest", "sha512"), "timestamp", GbValues.num(60))},
                new Object[] {"signuser", rec("sign", rec("key", clientKeyPem, "certificate", clientCertPem), "username", "acme",
                        "password", "pw", "password_type", "digest")});
        for (Object[] cs : cases) {
            Soap.Service s = soap.service(wsdl, rec("endpoint", base + "/raw?case=" + cs[0], "security", cs[1]));
            s.call("echo", rec("s", "signed & sealed"));
            out.add("SIGNED " + cs[0]);
            assertValidSignature(replay.sentBody("/raw?case=" + cs[0]));
        }
        Soap.Service s12 = soap.service(base + "/soap12?wsdl", rec("endpoint", base + "/raw?case=sign12", "security",
                rec("sign", rec("key", clientKeyPem, "certificate", clientCertPem))));
        s12.call("echo", rec("s", "twelve"));
        out.add("SIGNED sign12");
        assertValidSignature(replay.sentBody("/raw?case=sign12"));
        sent = replay.sentBody("/raw?case=sign256");
        check("signing adds a Timestamp of 300 seconds", sent.contains("<wsu:Timestamp wsu:Id=\"TS-1\">"), true);
        check("in order: Timestamp, certificate, Signature", sent.indexOf("<wsu:Timestamp") < sent.indexOf("<wsse:BinarySecurityToken")
                && sent.indexOf("<wsse:BinarySecurityToken") < sent.indexOf("<ds:Signature"), true);

        out.add("-- signed answers, read by the pinned certificate");
        for (String kase : List.of("ok", "sha1")) {
            Soap.Service s = soap.service(wsdl, rec("endpoint", base + "/signed?case=" + kase, "security", rec("verify", scert)));
            Object r = s.call("add", rec("a", GbValues.num(2), "b", GbValues.num(40)));
            check("a signed answer read (" + kase + ")", org.gbasic.migration.runtime.GbCodec.jsonEncode(r), "{\"addResult\":42}");
        }
        String[][] refusals = {
            {"tampered", "was changed after it was signed: the element 'Body-9' is not what was signed"},
            {"tsonly", "has a signature that does not cover its Body, so the Body is not what was signed"},
            {"wrapped", "has a signature that does not cover its Body, so the Body is not what was signed"},
            {"wrapped_dup", "has a signed reference to 'Body-9' that cannot be read: xml.canonicalize: 2 elements have {" + WSU
                    + "}Id=\"Body-9\", and a signed ID must be one element's (two is how a signature is wrapped round other content)"},
            {"expired", "expired at "},
            {"unsigned", "is not signed (its wsse:Security has no ds:Signature), and security's verify asks that it be"},
            {"othercert", "is signed with another certificate than the one security's verify pins"},
            {"encrypted", "is encrypted (xenc:EncryptedData), which is not read"},
            {"forged", "has a signature that does not verify with the certificate security's verify pins"},
            {"flipped", "has a signature that does not verify with the certificate security's verify pins"}};
        for (String[] rf : refusals) {
            Soap.Service s = soap.service(wsdl, rec("endpoint", base + "/signed?case=" + rf[0], "security", rec("verify", scert)));
            said("refused: " + rf[0], () -> s.call("add", rec("a", GbValues.num(2), "b", GbValues.num(40))),
                    "soap: the answer from " + base + "/signed?case=" + rf[0] + " " + rf[1]);
        }
        Soap.Service empty = soap.service(wsdl, rec("endpoint", base + "/raw?case=empty", "security", rec("verify", scert)));
        said("an answer with no security header", () -> empty.call("add", rec("a", GbValues.num(2), "b", GbValues.num(40))),
                "soap: the answer from " + base + "/raw?case=empty is not signed (it has no wsse:Security header), and security's verify asks that it be");

        out.add("-- the option refused, before anything is sent");
        said("a field it has not", () -> soap.client(base, rec("security", rec("usrname", "a"))),
                "soap: security has no field 'usrname' (its fields are: username, password, password_type, timestamp, sign, verify)");
        said("a username without a password", () -> soap.client(base, rec("security", rec("username", "a"))),
                "soap: security gives a username without a password");
        said("a password type", () -> soap.client(base, rec("security", rec("username", "a", "password", "b", "password_type", "plain"))),
                "soap: security's password_type is \"text\" or \"digest\", not plain");
        said("a timestamp of 0", () -> soap.client(base, rec("security", rec("timestamp", GbValues.num(0)))),
                "soap: security's timestamp is the whole seconds a message is good for, from 1");
        said("signing with SHA-1", () -> soap.client(base, rec("security", rec("sign", rec("key", clientKeyPem, "certificate",
                clientCertPem, "digest", "sha1")))),
                "soap: security's sign digest sha1 is refused: SHA-1 signatures are forgeable (sha256 or sha512)");
        said("a key and a certificate that are not a pair", () -> soap.client(base, rec("security", rec("sign", rec("key", otherKeyPem,
                "certificate", clientCertPem)))),
                "soap: security's sign key and certificate do not belong together (the certificate is for another key)");
        said("a key with no certificate", () -> soap.client(base, rec("security", rec("sign", rec("key", clientKeyPem)))),
                "soap: security's sign needs both its key and its certificate");
        String notCert;
        try {
            soap.client(base, rec("security", rec("verify", "not a certificate")));
            notCert = "";
        } catch (GbError e) {
            notCert = e.getMessage();
        }
        check("verify that is not a certificate", notCert.startsWith("soap: security's verify is not an X.509 certificate (PEM text or DER): "), true);

        out.add("");
        out.add("checks: " + checks);
        out.add("mismatches: " + bad);
        assertEquals(SoapReplay.fixture("wsse_test.out"), String.join("\n", out) + "\n");
    }

    /** The JDK's XML Signature validator (secure validation on) accepts the envelope this library signed. */
    private static void assertValidSignature(String envelope) throws Exception {
        Document doc = dom(envelope);
        NodeList all = doc.getElementsByTagNameNS("*", "*");
        for (int i = 0; i < all.getLength(); i++) {
            Element e = (Element) all.item(i);
            if (e.hasAttributeNS(WSU, "Id")) {
                e.setIdAttributeNS(WSU, "Id", true);
            }
        }
        NodeList sigs = doc.getElementsByTagNameNS(XMLSignature.XMLNS, "Signature");
        assertEquals(1, sigs.getLength());
        DOMValidateContext ctx = new DOMValidateContext(clientCert.getPublicKey(), sigs.item(0));
        ctx.setProperty("org.jcp.xml.dsig.secureValidation", Boolean.TRUE);
        XMLSignature sig = XMLSignatureFactory.getInstance("DOM").unmarshalXMLSignature(ctx);
        assertTrue(sig.validate(ctx), "the JDK does not validate the signature");
        assertEquals(2, sig.getSignedInfo().getReferences().size());
    }

    private static Document dom(String xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void aSignedEnvelopeIsReadBackAndAChangedOneRefused() throws Exception {
        Soap soap = new SoapReplay(LOOSE).soap();
        Map<String, Object> signer = soap.client(SoapReplay.BASE + "/x", rec("security",
                rec("sign", rec("key", clientKey, "certificate", clientCert.getEncoded(), "digest", "sha512"))));
        String envelope = soap.envelope(signer, "<m:r xmlns:m=\"urn:m\"><m:v>1</m:v></m:r>", List.of());
        Map<String, Object> reader = soap.client(SoapReplay.BASE + "/x", rec("security", rec("verify", clientCertPem)));
        assertEquals(Map.of("v", "1"), soap.values(soap.reply(reader, GbValues.num(200), envelope)));
        GbError changed = assertThrows(GbError.class, () -> soap.reply(reader, GbValues.num(200),
                envelope.replace("<m:v>1</m:v>", "<m:v>2</m:v>")));
        assertTrue(changed.getMessage().endsWith("was changed after it was signed: the element 'id-Body' is not what was signed"));
        assertFalse(envelope.contains("@@SIGNATURE@@"));
        Map<String, Object> other = soap.client(SoapReplay.BASE + "/x", rec("security", rec("verify",
                Files.readString(SoapReplay.FIXTURES.resolve("service.pem")))));
        assertThrows(GbError.class, () -> soap.reply(other, GbValues.num(200), envelope));
        assertEquals(Missing.UNKNOWN, soap.values(Missing.UNKNOWN));
    }
}
