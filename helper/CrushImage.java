import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/*
 * The image's helper for CrushFTP 10 and 11 and CrushMFT 27, called by the
 * start script:
 *
 *   build <folder, jar or zip>           prints "<major> <build>", as "11 11.5.5_148"
 *   staged <folder>                      prints the 27 build prepared for the next start, if any
 *   check <zip> <major>                  tests a download, then prints its major and build
 *   newer <build> <build>                exits 0 when the first build is newer, 1 when not
 *   install <zip> <folder> fresh|update  installs a checked 10 or 11 zip
 *   stage <zip> <folder>                 prepares a checked 27 download for CrushLauncher
 *   place <folder>                       installs the prepared 27 version at the top of a new folder
 *   setaside <folder>                    moves a 10 or 11 install's program files into backup/image/
 *   admin <folder> <user>                makes or resets the administrator, password on stdin
 *   libraries <folder> <jars>            copies the image's jars into plugins/lib: all on 10, Derby's on 11
 *
 * A refusal prints its reason on stderr and exits 2.
 */
public final class CrushImage {

    private CrushImage() {
    }

    /** A reason to stop, printed for the start script's log. */
    static final class Refusal extends Exception {
        private static final long serialVersionUID = 1L;

        Refusal(String message) {
            super(message);
        }
    }

    public static void main(String[] args) {
        int status;
        try {
            status = run(args);
        } catch (Refusal refusal) {
            say(refusal.getMessage());
            status = 2;
        } catch (IOException failure) {
            say(plain(failure));
            status = 2;
        } catch (GeneralSecurityException failure) {
            say("a signature or checksum could not be checked: " + failure.getMessage());
            status = 2;
        } catch (InvocationTargetException failure) {
            say("the administrator could not be written: " + failure.getCause());
            status = 2;
        } catch (ReflectiveOperationException failure) {
            say("the jar could not be run: " + failure.getMessage());
            status = 2;
        }
        System.exit(status);
    }

    /** Writes a line on standard error labeled as the start script labels its own, in color unless NO_COLOR is set. */
    static void say(String text) {
        String tag = System.getenv("NO_COLOR") == null || System.getenv("NO_COLOR").isEmpty()
                ? "\033[36mcrushftp-image:\033[0m" : "crushftp-image:";
        System.err.println(tag + " " + text);
    }

    /** A file error as a sentence: which path, and what stopped it. */
    static String plain(IOException failure) {
        if (failure instanceof AccessDeniedException denied) {
            String path = denied.getOtherFile() != null ? denied.getOtherFile() : denied.getFile();
            return path + " could not be written: permission denied";
        }
        if (failure instanceof NoSuchFileException missing) {
            return missing.getFile() + " does not exist";
        }
        if (failure instanceof FileSystemException other && other.getFile() != null) {
            return other.getFile() + " could not be changed: " + other.getReason();
        }
        return failure.getMessage() != null ? failure.getMessage() : "a file could not be read or written";
    }

    static int run(String[] args)
            throws Refusal, IOException, GeneralSecurityException, ReflectiveOperationException {
        if (args.length == 0) {
            throw new Refusal("usage: build, staged, check, newer, install or stage");
        }
        switch (args[0]) {
            case "build" -> {
                expect(args, 2);
                Build build = buildOf(Path.of(args[1]));
                System.out.println(build.major() + " " + build);
                return 0;
            }
            case "staged" -> {
                expect(args, 2);
                String staged = staged(Path.of(args[1]));
                if (!staged.isEmpty()) {
                    System.out.println(staged);
                }
                return 0;
            }
            case "check" -> {
                expect(args, 3);
                Download download = Download.check(Path.of(args[1]), Product.of(args[2]));
                System.out.println(download.product().major + " " + download.build());
                return 0;
            }
            case "newer" -> {
                expect(args, 3);
                return Build.parse(args[1]).compareTo(Build.parse(args[2])) > 0 ? 0 : 1;
            }
            case "install" -> {
                expect(args, 4);
                boolean update = switch (args[3]) {
                    case "fresh" -> false;
                    case "update" -> true;
                    default -> throw new Refusal("install takes fresh or update, not " + args[3]);
                };
                Download download = Download.check(Path.of(args[1]), Product.ofZip(Path.of(args[1])));
                System.out.println(install(download, Path.of(args[2]), update));
                return 0;
            }
            case "stage" -> {
                expect(args, 3);
                Download download = Download.check(Path.of(args[1]), Product.CRUSHMFT_27);
                System.out.println(stage(download, Path.of(args[2])));
                return 0;
            }
            case "place" -> {
                expect(args, 2);
                System.out.println(place(Path.of(args[1])));
                return 0;
            }
            case "setaside" -> {
                expect(args, 2);
                System.out.println(setAside(Path.of(args[1])));
                return 0;
            }
            case "admin" -> {
                expect(args, 3);
                admin(Path.of(args[1]), args[2]);
                return 0;
            }
            case "libraries" -> {
                expect(args, 3);
                for (String change : libraries(Path.of(args[1]), Path.of(args[2]))) {
                    System.out.println(change);
                }
                return 0;
            }
            default -> throw new Refusal("unknown command " + args[0]);
        }
    }

    static void expect(String[] args, int count) throws Refusal {
        if (args.length != count) {
            throw new Refusal(args[0] + " takes " + (count - 1) + " arguments");
        }
    }

    /** A product's major version, the folder in its zip, and its main jar. */
    enum Product {
        CRUSHFTP_10(10, "CrushFTP10", "CrushFTP.jar"),
        CRUSHFTP_11(11, "CrushFTP11", "CrushFTP.jar"),
        CRUSHMFT_27(27, "CrushMFT27", "CrushMFT.jar");

        final int major;
        final String folder;
        final String jar;

        Product(int major, String folder, String jar) {
            this.major = major;
            this.folder = folder;
            this.jar = jar;
        }

        static Product of(String major) throws Refusal {
            for (Product product : values()) {
                if (Integer.toString(product.major).equals(major)) {
                    return product;
                }
            }
            throw new Refusal("no CrushFTP or CrushMFT has the major version " + major);
        }

        /** The product whose folder is the first part of the zip's first name. */
        static Product ofZip(Path zip) throws Refusal, IOException {
            try (ZipFile file = new ZipFile(zip.toFile())) {
                var entries = file.entries();
                if (!entries.hasMoreElements()) {
                    throw new Refusal(zip + " is an empty zip");
                }
                String first = entries.nextElement().getName().split("/", -1)[0];
                for (Product product : values()) {
                    if (product.folder.equals(first)) {
                        return product;
                    }
                }
                throw new Refusal(zip + " contains " + printable(first) + ", not a CrushFTP or CrushMFT folder");
            }
        }
    }

    /** A build such as 11.5.5_148, ordered by its four numbers. */
    record Build(long major, long minor, long patch, long number) implements Comparable<Build> {

        static final Pattern FORM = Pattern.compile("(\\d{1,18})\\.(\\d{1,18})\\.(\\d{1,18})_(\\d{1,18})");
        static final Comparator<Build> ORDER = Comparator.comparingLong(Build::major)
                .thenComparingLong(Build::minor)
                .thenComparingLong(Build::patch)
                .thenComparingLong(Build::number);

        static Build parse(String text) throws Refusal {
            Matcher form = FORM.matcher(text);
            if (!form.matches()) {
                throw new Refusal(printable(text) + " is not a build of the form 11.5.5_148");
            }
            return new Build(Long.parseLong(form.group(1)), Long.parseLong(form.group(2)),
                    Long.parseLong(form.group(3)), Long.parseLong(form.group(4)));
        }

        @Override
        public int compareTo(Build other) {
            return ORDER.compare(this, other);
        }

        @Override
        public String toString() {
            return major + "." + minor + "." + patch + "_" + number;
        }
    }

    /** The build of an installed folder, a CrushFTP.jar or CrushMFT.jar, or a download. */
    static Build buildOf(Path path) throws Refusal, IOException {
        if (Files.isDirectory(path)) {
            for (String jar : List.of("CrushMFT.jar", "CrushFTP.jar")) {
                Path file = path.resolve(jar);
                if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    return buildOf(file);
                }
            }
            throw new Refusal(path + " contains no CrushFTP.jar or CrushMFT.jar");
        }
        try (ZipFile zip = new ZipFile(path.toFile())) {
            ZipEntry status = zip.getEntry(SERVER_STATUS);
            if (status != null) {
                try (InputStream in = zip.getInputStream(status)) {
                    return serverStatusBuild(in.readAllBytes());
                }
            }
        }
        Product product = Product.ofZip(path);
        try (ZipFile zip = new ZipFile(path.toFile())) {
            ZipEntry jar = zip.getEntry(product.folder + "/" + product.jar);
            if (jar == null) {
                throw new Refusal(path + " has no " + product.folder + "/" + product.jar);
            }
            try (InputStream in = zip.getInputStream(jar)) {
                return serverStatusBuild(serverStatusOf(in.readAllBytes()));
            }
        }
    }

    static final String SERVER_STATUS = "crushftp/server/ServerStatus.class";
    static final Pattern VERSION = Pattern.compile("Version (\\d{1,18}\\.\\d{1,18}\\.\\d{1,18})");
    static final Pattern NUMBER = Pattern.compile("_(\\d{1,18})");

    static byte[] serverStatusOf(byte[] jar) throws Refusal, IOException {
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                if (entry.getName().equals(SERVER_STATUS)) {
                    return in.readAllBytes();
                }
            }
        }
        throw new Refusal("the jar has no " + SERVER_STATUS);
    }

    /** ServerStatus contains the version as "Version 11.5.5" and the build number as "_148". */
    static Build serverStatusBuild(byte[] classFile) throws Refusal, IOException {
        Set<String> versions = new HashSet<>();
        Set<String> numbers = new HashSet<>();
        for (String constant : stringConstants(classFile)) {
            Matcher version = VERSION.matcher(constant);
            if (version.matches()) {
                versions.add(version.group(1));
            }
            Matcher number = NUMBER.matcher(constant);
            if (number.matches()) {
                numbers.add(number.group(1));
            }
        }
        if (versions.size() != 1 || numbers.size() != 1) {
            throw new Refusal("ServerStatus contains " + versions.size() + " versions and "
                    + numbers.size() + " build numbers, not one of each");
        }
        return Build.parse(versions.iterator().next() + "_" + numbers.iterator().next());
    }

    /** The String literals of a class file, read from its constant pool. */
    static List<String> stringConstants(byte[] classFile) throws Refusal, IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classFile));
        if (in.readInt() != 0xCAFEBABE) {
            throw new Refusal("ServerStatus is not a class file");
        }
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        String[] utf8 = new String[count];
        List<Integer> literals = new ArrayList<>();
        for (int index = 1; index < count; index++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> utf8[index] = in.readUTF();
                case 8 -> literals.add(in.readUnsignedShort());
                case 7, 16, 19, 20 -> in.skipNBytes(2);
                case 15 -> in.skipNBytes(3);
                case 3, 4, 9, 10, 11, 12, 17, 18 -> in.skipNBytes(4);
                case 5, 6 -> {
                    in.skipNBytes(8);
                    index++;
                }
                default -> throw new Refusal("ServerStatus has the unknown constant tag " + tag);
            }
        }
        List<String> strings = new ArrayList<>();
        for (int literal : literals) {
            if (literal <= 0 || literal >= count || utf8[literal] == null) {
                throw new Refusal("ServerStatus has a String constant without its text");
            }
            strings.add(utf8[literal]);
        }
        return strings;
    }

    /** A file of a download: its zip entry and its SHA-256. */
    record Entry(ZipEntry zip, String sha256) {
    }

    /** A download whose every entry was read, matched its CRC and size, and has a safe name. */
    record Download(Path path, Product product, Build build, Map<String, Entry> files, Release release) {

        static Download check(Path path, Product product)
                throws Refusal, IOException, GeneralSecurityException {
            Map<String, Entry> files = new LinkedHashMap<>();
            ByteArrayOutputStream jar = new ByteArrayOutputStream();
            ByteArrayOutputStream releaseText = new ByteArrayOutputStream();
            try (ZipFile zip = new ZipFile(path.toFile())) {
                Set<String> names = new HashSet<>();
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (!names.add(entry.getName())) {
                        throw new Refusal("the zip lists " + printable(entry.getName()) + " twice");
                    }
                    String relative = relative(entry.getName(), product.folder);
                    if (entry.isDirectory()) {
                        continue;
                    }
                    if (relative.isEmpty()) {
                        throw new Refusal("the zip has a file named " + product.folder);
                    }
                    OutputStream keep = relative.equals(product.jar) ? jar
                            : relative.equals("release.txt") ? releaseText : null;
                    files.put(relative, new Entry(entry, readEntry(zip, entry, keep)));
                }
            }
            if (!files.containsKey(product.jar)) {
                throw new Refusal("the zip has no " + product.folder + "/" + product.jar);
            }
            Build build = serverStatusBuild(serverStatusOf(jar.toByteArray()));
            if (build.major() != product.major) {
                throw new Refusal("the zip contains " + build + ", not a " + product.major + " build");
            }
            Release release = null;
            if (product == Product.CRUSHMFT_27) {
                if (!files.containsKey("release.txt")) {
                    throw new Refusal("the zip has no " + product.folder + "/release.txt");
                }
                release = Release.verify(releaseText.toByteArray(), product);
                if (!release.version().equals(build)) {
                    throw new Refusal("release.txt is for " + release.version() + " but CrushMFT.jar is " + build);
                }
                for (FileLine line : release.files().values()) {
                    Entry entry = files.get(line.path());
                    if (entry == null) {
                        throw new Refusal(printable(line.path()) + " is missing from the zip");
                    }
                    if (entry.zip().getSize() != line.size()) {
                        throw new Refusal(printable(line.path()) + " is " + entry.zip().getSize()
                                + " bytes, and release.txt lists " + line.size());
                    }
                    if (!entry.sha256().equals(line.sha256())) {
                        throw new Refusal(printable(line.path()) + " is not the file listed in release.txt (its SHA-256 is different)");
                    }
                }
            }
            return new Download(path, product, build, files, release);
        }
    }

    /** A zip name made relative to the product's folder, refusing anything that could leave it. */
    static String relative(String name, String folder) throws Refusal {
        if (name.indexOf('\\') >= 0 || name.indexOf('\0') >= 0 || name.startsWith("/")) {
            throw new Refusal("the zip has a name that is not allowed: " + printable(name));
        }
        String[] parts = name.split("/", -1);
        if (!parts[0].equals(folder)) {
            throw new Refusal("the zip contains " + printable(name) + " outside " + folder + "/");
        }
        StringBuilder relative = new StringBuilder();
        for (int index = 1; index < parts.length; index++) {
            String part = parts[index];
            if (part.isEmpty() && index == parts.length - 1) {
                break;
            }
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                throw new Refusal("the zip has a name with an empty, . or .. part: " + printable(name));
            }
            if (relative.length() > 0) {
                relative.append('/');
            }
            relative.append(part);
        }
        return relative.toString();
    }

    /** Reads an entry to its end, into the sink when one is given, and returns its SHA-256. */
    static String readEntry(ZipFile zip, ZipEntry entry, OutputStream sink)
            throws Refusal, IOException, GeneralSecurityException {
        CRC32 crc = new CRC32();
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        long size = 0;
        byte[] buffer = new byte[1 << 16];
        try (InputStream in = zip.getInputStream(entry)) {
            for (int read = in.read(buffer); read != -1; read = in.read(buffer)) {
                crc.update(buffer, 0, read);
                sha256.update(buffer, 0, read);
                if (sink != null) {
                    sink.write(buffer, 0, read);
                }
                size += read;
            }
        }
        if (entry.getSize() < 0 || size != entry.getSize()) {
            throw new Refusal(printable(entry.getName()) + " is " + size + " bytes, and the zip lists " + entry.getSize());
        }
        if (entry.getCrc() < 0 || crc.getValue() != entry.getCrc()) {
            throw new Refusal(printable(entry.getName()) + " does not match its CRC");
        }
        return HexFormat.of().formatHex(sha256.digest());
    }

    /** A line of release.txt naming one program file. */
    record FileLine(String sha256, long size, String kind, String path) {
    }

    /**
     * CrushMFT's signed list of its program files. The root keys are the
     * ones in CrushLauncher.jar; a root signs the release key, which signs
     * the list.
     */
    record Release(Build version, Map<String, FileLine> files, byte[] text) {

        static final String MARK = "\n--signature--\n";
        static final Map<String, String> ROOTS = Map.of(
                "crushftp-root-2027a", "MCowBQYDK2VwAyEAP9xOTwZQ9xeDjd832R6/mZ/LiWtHIXKJqsPrLrTlwuY=",
                "crushftp-root-2027b", "MCowBQYDK2VwAyEAV6rBFmPOpybraaQaxxtPSAPUNT41YhyC1pDILROXUG0=");
        static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");
        static final Pattern SIZE = Pattern.compile("\\d{1,18}");

        static Release verify(byte[] bytes, Product product) throws Refusal, GeneralSecurityException {
            String text = utf8(bytes, "release.txt");
            int cut = text.indexOf(MARK);
            if (cut < 0 || text.indexOf(MARK, cut + 1) >= 0) {
                throw new Refusal("release.txt has no single signature block");
            }
            String signed = text.substring(0, cut + 1);
            Map<String, List<String>> block = new LinkedHashMap<>();
            for (String line : text.substring(cut + MARK.length()).split("\n")) {
                if (line.isEmpty()) {
                    continue;
                }
                String[] columns = line.split("\t", -1);
                if (columns.length < 2 || block.put(columns[0], List.of(columns).subList(1, columns.length)) != null) {
                    throw new Refusal("release.txt's signature block has a line that is not one named value: "
                            + printable(line));
                }
            }
            String key = single(block, "key");
            String keyPublic = single(block, "key_public");
            String root = single(block, "root");
            List<String> valid = block.get("key_valid");
            if (valid == null || valid.size() != 2) {
                throw new Refusal("release.txt's key_valid does not have two dates");
            }
            String rootKey = ROOTS.get(root);
            if (rootKey == null) {
                throw new Refusal("release.txt's key is signed under the root " + printable(root)
                        + ", which is not one of the roots in this image");
            }
            verifySignature(rootKey, "key\t" + key + "\nkey_public\t" + keyPublic + "\nkey_valid\t"
                    + valid.get(0) + "\t" + valid.get(1) + "\n", single(block, "root_sig"),
                    "the root " + root + " did not sign the release key " + printable(key));
            verifySignature(keyPublic, signed, single(block, "sig"),
                    "the release key " + printable(key) + " did not sign release.txt");

            if (!signed.startsWith("crushftp-release\t1\n")) {
                throw new Refusal("release.txt is not a version 1 manifest");
            }
            Map<String, String> header = new LinkedHashMap<>();
            Map<String, FileLine> files = new LinkedHashMap<>();
            for (String line : signed.split("\n")) {
                if (line.startsWith("file\t")) {
                    String[] columns = line.split("\t", -1);
                    if (columns.length != 5 || !SHA256.matcher(columns[1]).matches()
                            || !SIZE.matcher(columns[2]).matches()) {
                        throw new Refusal("release.txt has a file line that is not well formed: " + printable(line));
                    }
                    relative(product.folder + "/" + columns[4], product.folder);
                    FileLine file = new FileLine(columns[1], Long.parseLong(columns[2]), columns[3], columns[4]);
                    if (files.put(file.path(), file) != null) {
                        throw new Refusal("release.txt lists " + printable(file.path()) + " twice");
                    }
                } else {
                    int tab = line.indexOf('\t');
                    if (tab <= 0 || header.put(line.substring(0, tab), line.substring(tab + 1)) != null) {
                        throw new Refusal("release.txt has a line that is not one named value: " + printable(line));
                    }
                }
            }
            if (!"CrushMFT".equals(header.get("product"))
                    || !Integer.toString(product.major).equals(header.get("major"))) {
                throw new Refusal("release.txt is for " + printable(String.valueOf(header.get("product"))) + " "
                        + printable(String.valueOf(header.get("major"))) + ", not CrushMFT " + product.major);
            }
            Build version = Build.parse(String.valueOf(header.get("version")));
            try {
                LocalDate signedOn = Instant.parse(String.valueOf(header.get("signed_at")))
                        .atZone(ZoneOffset.UTC).toLocalDate();
                if (signedOn.isBefore(LocalDate.parse(valid.get(0))) || signedOn.isAfter(LocalDate.parse(valid.get(1)))) {
                    throw new Refusal("release.txt was signed " + signedOn + ", outside its key's dates "
                            + valid.get(0) + " to " + valid.get(1));
                }
            } catch (DateTimeParseException unreadable) {
                throw new Refusal("release.txt has a date that cannot be read: " + unreadable.getParsedString());
            }
            return new Release(version, files, bytes);
        }

        static String single(Map<String, List<String>> block, String name) throws Refusal {
            List<String> values = block.get(name);
            if (values == null || values.size() != 1 || values.get(0).isEmpty()) {
                throw new Refusal("release.txt's signature block has no single " + name);
            }
            return values.get(0);
        }

        static void verifySignature(String publicKey, String message, String signature, String failure)
                throws Refusal, GeneralSecurityException {
            byte[] keyBytes;
            byte[] signatureBytes;
            try {
                keyBytes = Base64.getDecoder().decode(publicKey);
                signatureBytes = Base64.getDecoder().decode(signature);
            } catch (IllegalArgumentException notBase64) {
                throw new Refusal(failure + ": a key or signature is not base64");
            }
            PublicKey key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(keyBytes));
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(key);
            verifier.update(message.getBytes(StandardCharsets.UTF_8));
            if (!verifier.verify(signatureBytes)) {
                throw new Refusal(failure);
            }
        }
    }

    static String utf8(byte[] bytes, String what) throws Refusal {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException notText) {
            throw new Refusal(what + " is not plain UTF-8 text");
        }
    }

    /** Files an owner may have changed. An update does not replace one that exists. */
    static final Set<String> KEPT = Set.of("mime_types.txt", "expired.html", "favicon.ico", "logo.png",
            "AttachmentRedirectorSettings.xml", "crushftp_init.sh", "CrushFTP.command", "Info.plist",
            "win_service.jar");

    /** Mac and Windows folder litter in the zips, never installed. */
    static final Set<String> LITTER = Set.of(".ds_store", "thumbs.db");

    /**
     * Installs a 10 or 11 download into the folder. A fresh folder gets every
     * file. An installed one gets the program files: users/ and the files in
     * KEPT that already exist stay as they are, and every file replaced goes
     * first into a zip under backup/image/. Files are unpacked beside the
     * folder's contents and moved into place only once all are unpacked.
     */
    static String install(Download download, Path folder, boolean update)
            throws Refusal, IOException, GeneralSecurityException {
        if (download.product() == Product.CRUSHMFT_27) {
            throw new Refusal("CrushMFT 27 is prepared for its launcher, not installed");
        }
        Build before = update && Files.isRegularFile(folder.resolve("CrushFTP.jar"), LinkOption.NOFOLLOW_LINKS)
                ? buildOf(folder) : null;
        Path staging = folder.resolve(".image-install");
        deleteTree(staging);
        Files.createDirectories(staging);

        List<String> placed = new ArrayList<>();
        int kept = 0;
        try (ZipFile zip = new ZipFile(download.path().toFile())) {
            for (Map.Entry<String, Entry> file : download.files().entrySet()) {
                String relative = file.getKey();
                String name = relative.substring(relative.lastIndexOf('/') + 1);
                if (LITTER.contains(name.toLowerCase(Locale.ROOT))) {
                    continue;
                }
                if (update && (relative.startsWith("users/")
                        || KEPT.contains(name) && Files.exists(folder.resolve(relative), LinkOption.NOFOLLOW_LINKS))) {
                    kept++;
                    continue;
                }
                Path target = within(staging, relative);
                Files.createDirectories(target.getParent());
                try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                    if (!readEntry(zip, file.getValue().zip(), out).equals(file.getValue().sha256())) {
                        throw new Refusal(printable(relative) + " changed while it was unpacked");
                    }
                }
                placed.add(relative);
            }
        }

        List<String> replaced = new ArrayList<>();
        for (String relative : placed) {
            Path target = within(folder, relative);
            for (Path parent = target.getParent(); !parent.equals(folder); parent = parent.getParent()) {
                if (Files.isSymbolicLink(parent)
                        || Files.exists(parent, LinkOption.NOFOLLOW_LINKS) && !Files.isDirectory(parent, LinkOption.NOFOLLOW_LINKS)) {
                    throw new Refusal(folder.relativize(parent) + " in the install is not a plain folder; nothing was changed");
                }
            }
            if (Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)) {
                throw new Refusal(relative + " in the install is a folder; nothing was changed");
            }
            Path existing = target.getParent();
            while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
                existing = existing.getParent();
            }
            if (!Files.isWritable(existing)) {
                throw new Refusal(existing + " cannot be written by the user the image runs CrushFTP as,"
                        + " so " + printable(relative) + " could not be installed; nothing was changed");
            }
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                replaced.add(relative);
            }
        }

        String backup = "no backup, nothing was replaced";
        if (!replaced.isEmpty()) {
            String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC).format(Instant.now());
            Path zipPath = folder.resolve("backup/image/" + (before == null ? "unknown" : before.toString())
                    + "-before-" + download.build() + "-" + stamp + ".zip");
            Files.createDirectories(zipPath.getParent());
            try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zipPath, StandardOpenOption.CREATE_NEW))) {
                for (String relative : replaced) {
                    out.putNextEntry(new ZipEntry(relative));
                    Files.copy(within(folder, relative), out);
                    out.closeEntry();
                }
            }
            backup = "the " + replaced.size() + " replaced files are in " + folder.relativize(zipPath)
                    + pruneBackups(zipPath.getParent());
        }

        for (String relative : placed) {
            Path target = within(folder, relative);
            Files.createDirectories(target.getParent());
            Files.move(within(staging, relative), target,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        deleteTree(staging);
        return download.build() + ": " + placed.size() + " files installed, " + kept + " not changed; " + backup;
    }

    /**
     * Stages a 27 download the way CrushLauncher expects an update: its
     * signed files into backup/updates/v<build>.part/, renamed to
     * v<build>/ with a complete marker, and backup/updates/next naming it.
     * The launcher checks it again and puts it at the top when it starts.
     */
    static String stage(Download download, Path folder) throws Refusal, IOException, GeneralSecurityException {
        Path updates = folder.resolve("backup/updates");
        String version = download.build().toString();
        if (markedBad(updates, version)) {
            throw new Refusal(version + " is marked bad on this volume (backup/updates/bad), so it is not prepared"
                    + " again; you can allow it on CrushMFT's update screen");
        }
        Path done = updates.resolve("v" + version);
        if (!Files.isRegularFile(done.resolve("complete"), LinkOption.NOFOLLOW_LINKS)) {
            Path part = updates.resolve("v" + version + ".part");
            deleteTree(part);
            deleteTree(done);
            Files.createDirectories(part);
            try (ZipFile zip = new ZipFile(download.path().toFile())) {
                for (FileLine line : download.release().files().values()) {
                    Path target = within(part, line.path());
                    Files.createDirectories(target.getParent());
                    try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                        if (!readEntry(zip, download.files().get(line.path()).zip(), out).equals(line.sha256())) {
                            throw new Refusal(printable(line.path()) + " changed while it was copied");
                        }
                    }
                }
            }
            Files.write(part.resolve("release.txt"), download.release().text(), StandardOpenOption.CREATE_NEW);
            Files.write(part.resolve("complete"), new byte[0], StandardOpenOption.CREATE_NEW);
            Files.move(part, done, StandardCopyOption.ATOMIC_MOVE);
        }
        Path next = updates.resolve("next");
        Path pending = updates.resolve("next.image");
        Files.writeString(pending, version + "\n");
        Files.move(pending, next, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return version;
    }

    /** The 27 build that backup/updates/next names, when its folder is complete. */
    static String staged(Path folder) throws Refusal, IOException {
        Path next = folder.resolve("backup/updates/next");
        if (!Files.isRegularFile(next, LinkOption.NOFOLLOW_LINKS)) {
            return "";
        }
        String version = Files.readString(next).strip();
        Build.parse(version);
        if (!Files.isRegularFile(folder.resolve("backup/updates/v" + version + "/complete"), LinkOption.NOFOLLOW_LINKS)) {
            return "";
        }
        return version;
    }

    /** Whether CrushLauncher has marked the version bad: a line of backup/updates/bad starting with it. */
    static boolean markedBad(Path updates, String version) throws IOException {
        Path bad = updates.resolve("bad");
        if (!Files.isRegularFile(bad, LinkOption.NOFOLLOW_LINKS)) {
            return false;
        }
        for (String line : Files.readAllLines(bad)) {
            String[] words = line.strip().split("\\s+");
            if (words[0].equals(version)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts the staged 27 version at the top of a folder that has none, each
     * file checked against the staged release.txt, CrushMFT.jar last, as
     * CrushLauncher does for a new folder; the administrator can then be
     * made before the server first starts.
     */
    static String place(Path folder) throws Refusal, IOException, GeneralSecurityException {
        if (Files.exists(folder.resolve("CrushMFT.jar"), LinkOption.NOFOLLOW_LINKS)) {
            throw new Refusal(folder + " already has a CrushMFT version at the top");
        }
        String version = staged(folder);
        if (version.isEmpty()) {
            throw new Refusal("no complete version is prepared in " + folder.resolve("backup/updates"));
        }
        Path from = folder.resolve("backup/updates/v" + version);
        byte[] text = Files.readAllBytes(from.resolve("release.txt"));
        Release release = Release.verify(text, Product.CRUSHMFT_27);
        if (!release.version().toString().equals(version)) {
            throw new Refusal(folder.relativize(from) + " contains release " + release.version() + ", not " + version);
        }
        List<FileLine> lines = new ArrayList<>(release.files().values());
        lines.sort(Comparator.comparing((FileLine line) -> line.path().equals(Product.CRUSHMFT_27.jar)));
        for (FileLine line : lines) {
            Path target = within(folder, line.path());
            Files.createDirectories(target.getParent());
            if (!copyChecked(within(from, line.path()), target).equals(line.sha256())) {
                throw new Refusal(printable(line.path()) + " in " + folder.relativize(from)
                        + " is not the file its release.txt names");
            }
        }
        Files.write(folder.resolve("release.txt"), text, StandardOpenOption.CREATE_NEW);
        Files.delete(folder.resolve("backup/updates/next"));
        return version + ": " + lines.size() + " files installed at the top of the volume";
    }

    /** Copies a file to a new one and returns the SHA-256 of what it copied. */
    static String copyChecked(Path source, Path target) throws IOException, GeneralSecurityException {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        byte[] buffer = new byte[1 << 16];
        try (InputStream in = Files.newInputStream(source, LinkOption.NOFOLLOW_LINKS);
                OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
            for (int read = in.read(buffer); read != -1; read = in.read(buffer)) {
                sha256.update(buffer, 0, read);
                out.write(buffer, 0, read);
            }
        }
        return HexFormat.of().formatHex(sha256.digest());
    }

    /** The top-level names of a CrushFTP 10 or 11 program, without users/. */
    static final List<String> PROGRAM = List.of("CrushFTP.jar", "CrushFTP.exe", "CrushFTP.command",
            "crushftp_init.sh", "install_readme_linux.txt", "install_readme_macos.txt",
            "install_readme_windows.txt", "OSX_scripts", "plugins", "WebInterface");

    /**
     * Moves a 10 or 11 install's program files into backup/image/ before a
     * newer major is installed. Its settings, users, jobs and keys stay
     * where they are.
     */
    static String setAside(Path folder) throws Refusal, IOException {
        Build build = buildOf(folder);
        if (build.major() > 11) {
            throw new Refusal(folder + " contains " + build + "; only CrushFTP 10 and 11 program files are moved into backup/image/");
        }
        Path aside = folder.resolve("backup/image/CrushFTP" + build.major() + "-" + build + "-program");
        if (Files.exists(aside, LinkOption.NOFOLLOW_LINKS)) {
            throw new Refusal(folder.relativize(aside) + " already exists; nothing was moved");
        }
        Files.createDirectories(aside);
        int moved = 0;
        for (String name : PROGRAM) {
            Path path = folder.resolve(name);
            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
                Files.move(path, aside.resolve(name), StandardCopyOption.ATOMIC_MOVE);
                moved++;
            }
        }
        return build + ": " + moved + " program entries moved to " + folder.relativize(aside);
    }

    /**
     * Makes or resets the administrator with the product's own -A, run in
     * this JVM so that the password, read from standard input, is on no
     * command line. The working directory must be the folder, where -A
     * writes users/.
     */
    static void admin(Path folder, String user) throws Refusal, IOException, ReflectiveOperationException {
        if (!Path.of("").toAbsolutePath().normalize().equals(folder.toAbsolutePath().normalize())) {
            throw new Refusal("admin must run with " + folder + " as its working directory");
        }
        String password = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        if (password.endsWith("\n")) {
            password = password.substring(0, password.length() - 1);
        }
        if (password.isEmpty()) {
            throw new Refusal("no password came on standard input");
        }
        Path jar = null;
        for (String name : List.of("CrushMFT.jar", "CrushFTP.jar")) {
            if (jar == null && Files.isRegularFile(folder.resolve(name), LinkOption.NOFOLLOW_LINKS)) {
                jar = folder.resolve(name);
            }
        }
        if (jar == null) {
            throw new Refusal(folder + " contains no CrushFTP.jar or CrushMFT.jar");
        }
        String mainClass;
        try (JarFile file = new JarFile(jar.toFile())) {
            Manifest manifest = file.getManifest();
            mainClass = manifest == null ? null : manifest.getMainAttributes().getValue("Main-Class");
        }
        if (mainClass == null) {
            throw new Refusal(jar + " has no Main-Class");
        }
        URLClassLoader loader = new URLClassLoader(new URL[] {jar.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
        loader.loadClass(mainClass).getMethod("main", String[].class)
                .invoke(null, (Object) new String[] {"-A", user, password});
    }

    /** The file name of a jar in the image: <artifact>-<version>.jar, as on Maven Central. */
    static final Pattern LIBRARY = Pattern.compile("([a-z][a-z0-9]*(?:-[a-z][a-z0-9]*)*)-(\\d{1,9}(?:\\.\\d{1,9})+)\\.jar");

    /**
     * Copies the jars in the image into plugins/lib as <artifact>.jar:
     * every one of them on CrushFTP 10, recording in .image/derby that the
     * volume's databases run on the image's Derby, and on CrushFTP 11 only
     * the Derby jars, when that record exists, since Derby cannot open a
     * database a newer Derby made. A jar with the same bytes, or with a
     * newer Bundle-Version than the image's, is not replaced. On 10 it then
     * adds the BouncyCastle resource the Common class loads. Returns one
     * line for each change made.
     */
    static List<String> libraries(Path folder, Path jars) throws Refusal, IOException {
        List<String> changes = new ArrayList<>();
        Build build = buildOf(folder);
        Path record = folder.resolve(".image/derby");
        boolean derbyOnly = build.major() == 11;
        if (build.major() != 10 && !(derbyOnly && Files.isRegularFile(record, LinkOption.NOFOLLOW_LINKS))) {
            return changes;
        }
        Path lib = folder.resolve("plugins/lib");
        if (!Files.isDirectory(lib, LinkOption.NOFOLLOW_LINKS)) {
            throw new Refusal(folder.relativize(lib) + " is not a plain folder");
        }
        List<Path> carried;
        try (var listing = Files.list(jars)) {
            carried = listing.sorted().toList();
        }
        if (carried.isEmpty()) {
            throw new Refusal(jars + " contains no jars");
        }
        List<String> placed = new ArrayList<>();
        String derby = null;
        for (Path jar : carried) {
            Matcher name = LIBRARY.matcher(jar.getFileName().toString());
            if (!name.matches() || !Files.isRegularFile(jar, LinkOption.NOFOLLOW_LINKS)) {
                throw new Refusal(jar + " is not a jar named <artifact>-<version>.jar");
            }
            String artifact = name.group(1);
            String version = name.group(2);
            if (artifact.equals("derby")) {
                derby = version;
            }
            if (derbyOnly && !artifact.startsWith("derby")) {
                continue;
            }
            Path target = lib.resolve(artifact + ".jar");
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
                    throw new Refusal(folder.relativize(target) + " is not a plain file, so it was not replaced");
                }
                if (Files.mismatch(jar, target) == -1) {
                    continue;
                }
                String held = bundleVersion(target);
                if (held != null && compareVersions(held, version) > 0) {
                    continue;
                }
            }
            Path pending = lib.resolve(artifact + ".jar.image");
            Files.deleteIfExists(pending);
            Files.copy(jar, pending);
            Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            placed.add(artifact + " " + version);
        }
        if (!placed.isEmpty()) {
            changes.add(build + ": plugins/lib now contains " + String.join(", ", placed) + " from the image");
        }
        if (build.major() == 10) {
            if (derby != null && !Files.isRegularFile(record, LinkOption.NOFOLLOW_LINKS)) {
                Path pending = folder.resolve(".image/derby.image");
                Files.createDirectories(record.getParent());
                Files.writeString(pending, derby + "\n");
                Files.move(pending, record, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            String resource = bouncyCastle(folder, build);
            if (!resource.isEmpty()) {
                changes.add(resource);
            }
        }
        return changes;
    }

    static final Pattern BUNDLE_VERSION = Pattern.compile("(\\d{1,9})\\.(\\d{1,9})(?:\\.(\\d{1,9}))?(?:\\.[0-9A-Za-z_-]{1,64})?");

    /**
     * The jar's Bundle-Version as dotted numbers, or null when it has none
     * this can read, as for a file that is not a zip. Derby writes its
     * point release into the third part, as 10.14.2000001 for 10.14.2.1,
     * and that is read back out.
     */
    static String bundleVersion(Path jar) throws IOException {
        String bundle;
        try (JarFile file = new JarFile(jar.toFile())) {
            Manifest manifest = file.getManifest();
            bundle = manifest == null ? null : manifest.getMainAttributes().getValue("Bundle-Version");
        } catch (ZipException notZip) {
            return null;
        }
        Matcher parts = bundle == null ? null : BUNDLE_VERSION.matcher(bundle.strip());
        if (parts == null || !parts.matches()) {
            return null;
        }
        String version = parts.group(1) + "." + parts.group(2);
        if (parts.group(3) != null) {
            long third = Long.parseLong(parts.group(3));
            version += third >= 1_000_000 ? "." + third / 1_000_000 + "." + third % 1_000_000 : "." + third;
        }
        return version;
    }

    static final Pattern BC_RESOURCE = Pattern.compile("/(bcprov-jdk18on-(\\d{1,9}(?:\\.\\d{1,9})*)\\.jar)");

    /**
     * CrushFTP 10 loads BouncyCastle through its class path as a resource
     * whose name is fixed in its Common class (/bcprov-jdk18on-1.80.jar in
     * 10.8.5_16). Its zip does not include that resource, and SFTP and PGP
     * cannot start without it. Unless another jar in plugins/lib provides
     * it, this writes plugins/lib/<name>-resource.jar, with the bytes of
     * plugins/lib/bcprov-jdk18on.jar under that name, when that jar's
     * Bundle-Version is at least the version in the name.
     */
    static String bouncyCastle(Path folder, Build build) throws Refusal, IOException {
        Matcher name = null;
        try (ZipFile jar = new ZipFile(folder.resolve("CrushFTP.jar").toFile())) {
            ZipEntry common = jar.getEntry("com/crushftp/client/Common.class");
            if (common == null) {
                return "";
            }
            try (InputStream in = jar.getInputStream(common)) {
                for (String constant : stringConstants(in.readAllBytes())) {
                    Matcher candidate = BC_RESOURCE.matcher(constant);
                    if (candidate.matches()) {
                        name = candidate;
                    }
                }
            }
        }
        if (name == null) {
            return "";
        }
        String entry = name.group(1);
        String version = name.group(2);
        Path lib = folder.resolve("plugins/lib");
        Path resource = lib.resolve(entry.replace(".jar", "-resource.jar"));
        List<Path> others;
        try (var listing = Files.list(lib)) {
            others = listing.filter(path -> path.getFileName().toString().endsWith(".jar"))
                    .filter(path -> !path.equals(resource))
                    .filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                    .toList();
        }
        for (Path path : others) {
            if (Files.size(path) > 0) {
                try (ZipFile jar = new ZipFile(path.toFile())) {
                    if (jar.getEntry(entry) != null) {
                        return "";
                    }
                }
            }
        }
        Path shipped = lib.resolve("bcprov-jdk18on.jar");
        if (!Files.isRegularFile(shipped, LinkOption.NOFOLLOW_LINKS)) {
            return build + " needs " + entry + ", and plugins/lib has no bcprov-jdk18on.jar to make it from";
        }
        String bundle = bundleVersion(shipped);
        if (bundle == null || compareVersions(bundle, version) < 0) {
            return build + " needs BouncyCastle " + version + ", and plugins/lib/bcprov-jdk18on.jar is "
                    + bundle + "; nothing was added";
        }
        byte[] bytes = Files.readAllBytes(shipped);
        if (Files.isRegularFile(resource, LinkOption.NOFOLLOW_LINKS)) {
            try (ZipFile jar = new ZipFile(resource.toFile())) {
                ZipEntry held = jar.getEntry(entry);
                if (held != null) {
                    try (InputStream in = jar.getInputStream(held)) {
                        if (Arrays.equals(in.readAllBytes(), bytes)) {
                            return "";
                        }
                    }
                }
            }
        }
        CRC32 crc = new CRC32();
        crc.update(bytes);
        ZipEntry stored = new ZipEntry(entry);
        stored.setMethod(ZipEntry.STORED);
        stored.setSize(bytes.length);
        stored.setCompressedSize(bytes.length);
        stored.setCrc(crc.getValue());
        Path pending = lib.resolve(entry.replace(".jar", "-resource.jar.image"));
        Files.deleteIfExists(pending);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(pending, StandardOpenOption.CREATE_NEW))) {
            out.putNextEntry(stored);
            out.write(bytes);
            out.closeEntry();
        }
        Files.move(pending, resource, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return build + " needs " + entry + ", which its zip does not include: " + folder.relativize(resource)
                + " now provides it from plugins/lib/bcprov-jdk18on.jar (Bundle-Version " + bundle + ")";
    }

    /** Compares dotted version numbers, such as 1.80 and 1.87, number by number. */
    static int compareVersions(String one, String two) {
        String[] a = one.split("\\.");
        String[] b = two.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            long x = i < a.length ? Long.parseLong(a[i]) : 0;
            long y = i < b.length ? Long.parseLong(b[i]) : 0;
            if (x != y) {
                return Long.compare(x, y);
            }
        }
        return 0;
    }

    /** The file names of update backups in backup/image/: <before>-before-<after>-<UTC time>.zip. */
    static final int BACKUPS_KEPT = 3;
    static final Pattern BACKUP_NAME = Pattern.compile(".+-before-.+-(\\d{8}-\\d{6})\\.zip");

    /** Deletes all but the newest BACKUPS_KEPT update backups, and returns how many as text for the log. */
    static String pruneBackups(Path directory) throws IOException {
        List<Path> backups;
        try (var listing = Files.list(directory)) {
            backups = new ArrayList<>(listing
                    .filter(path -> BACKUP_NAME.matcher(path.getFileName().toString()).matches())
                    .filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                    .toList());
        }
        backups.sort(Comparator.comparing(CrushImage::backupTime).reversed());
        List<Path> older = backups.subList(Math.min(BACKUPS_KEPT, backups.size()), backups.size());
        for (Path path : older) {
            Files.delete(path);
        }
        return older.isEmpty() ? "" : "; " + older.size() + " older backups deleted, the newest " + BACKUPS_KEPT + " kept";
    }

    static String backupTime(Path path) {
        Matcher name = BACKUP_NAME.matcher(path.getFileName().toString());
        return name.matches() ? name.group(1) : "";
    }

    /** A path inside the folder, refusing one that would leave it. */
    static Path within(Path folder, String relative) throws Refusal {
        Path path = folder.resolve(relative).normalize();
        if (!path.startsWith(folder.normalize()) || path.equals(folder.normalize())) {
            throw new Refusal(printable(relative) + " would leave " + folder);
        }
        return path;
    }

    /** Deletes a tree without following any symbolic link in it. */
    static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException failure) throws IOException {
                if (failure != null) {
                    throw failure;
                }
                Files.delete(directory);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** The text with control characters shown as escapes, for the log. */
    static String printable(String text) {
        StringBuilder shown = new StringBuilder();
        text.codePoints().forEach(c -> {
            if (c < 0x20 || c == 0x7f) {
                shown.append(String.format("\\x%02x", c));
            } else {
                shown.appendCodePoint(c);
            }
        });
        return shown.toString();
    }
}
