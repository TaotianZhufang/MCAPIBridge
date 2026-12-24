import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

import net.fabricmc.mappingio.MappingReader;
import net.fabricmc.mappingio.format.MappingFormat;
import net.fabricmc.mappingio.tree.MemoryMappingTree;
import net.fabricmc.mappingio.tree.MappingTreeView.ClassMappingView;
import net.fabricmc.mappingio.tree.MappingTreeView.MemberMappingView;
import net.fabricmc.tinyremapper.OutputConsumerPath;
import net.fabricmc.tinyremapper.TinyRemapper;
import net.fabricmc.tinyremapper.TinyUtils;
import org.objectweb.asm.*;

/**
 * Build-only namespace adapter for the Java 8 releases. Forge used MCP class names,
 * Fabric uses intermediary and Mojang did not publish names until 1.14.4. Derive
 * compilation names for the four earlier releases through the stable intermediary IDs.
 * Neither game classes nor mapping tables belong in a release jar.
 */
public final class ClassicMapper {
    private static final String IMAGE = "com/mojang/blaze3d/platform/NativeImage";
    private static final String TINY = "mappings/mappings.tiny";

    private static MemoryMappingTree read(Path zip, String entry) throws IOException {
        var tree = new MemoryMappingTree(true);
        try (var file = new ZipFile(zip.toFile());
             var reader = new BufferedReader(new InputStreamReader(file.getInputStream(file.getEntry(entry)),
                     java.nio.charset.StandardCharsets.UTF_8))) {
            MappingReader.read(reader, entry.equals(TINY) ? MappingFormat.TINY_2_FILE : MappingFormat.TSRG_FILE, tree);
        }
        return tree;
    }

    private static String name(MemberMappingView m) { return m == null ? "" : m.getDstName(0); }

    private static void aliases(Map<String, String> table, MemoryMappingTree anchor, MemoryMappingTree names) {
        for (var cls : anchor.getClasses()) {
            var c = names.getClass(cls.getSrcName(), 0);
            if (c == null) continue;
            table.put(cls.getDstName(0), c.getSrcName());
            for (var m : cls.getMethods()) {
                var member = c.getMethod(m.getSrcName(), m.getSrcDesc(), 0);
                if (member != null && m.getDstName(0).startsWith("method_"))
                    table.put(m.getDstName(0), member.getSrcName());
            }
            for (var f : cls.getFields()) {
                var field = c.getField(f.getSrcName(), f.getSrcDesc(), 0);
                if (field != null && f.getDstName(0).startsWith("field_"))
                    table.put(f.getDstName(0), field.getSrcName());
            }
        }
    }

    private static void table(Path output, Path client, Path intermediary, Path namesFile,
                              Path anchorFile, Path mcp) throws IOException {
        var names = new MemoryMappingTree(true);
        MappingReader.read(namesFile, MappingFormat.PROGUARD_FILE, names);
        var inter = read(intermediary, TINY);
        var srg = mcp == null ? new MemoryMappingTree() : read(mcp, "config/joined.tsrg");
        var stable = new HashMap<String, String>();
        if (!anchorFile.equals(intermediary)) aliases(stable, read(anchorFile, TINY), names);
        try (var jar = new ZipFile(client.toFile()); var out = new PrintWriter(Files.newBufferedWriter(output))) {
            out.println("tiny\t2\t0\tofficial\tnamed\tintermediary\tsrg");
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) continue;
                ClassReader cr;
                try (var in = jar.getInputStream(entry)) { cr = new ClassReader(in); }
                String raw = cr.getClassName();
                ClassMappingView fab = inter.getClass(raw), forge = srg.getClass(raw);
                ClassMappingView mojang = stable.isEmpty() ? names.getClass(raw, 0) : null;
                String iid = fab == null ? raw : fab.getDstName(0);
                String named = mojang != null ? mojang.getSrcName() : stable.getOrDefault(iid, iid);
                String runtime = forge == null ? raw : forge.getDstName(0);
                out.println(String.join("\t", "c", raw, named, iid, runtime));
                cr.accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override public FieldVisitor visitField(int access, String field, String desc,
                                                            String sig, Object value) {
                        var mapped = mojang == null ? null : mojang.getField(field, desc, 0);
                        var id = fab == null ? "" : name(fab.getField(field, desc));
                        var s = forge == null ? "" : name(forge.getField(field, null));
                        member("f", field, desc, mapped, id, s);
                        return null;
                    }
                    @Override public MethodVisitor visitMethod(int access, String method, String desc,
                                                              String sig, String[] exceptions) {
                        if (method.startsWith("<")) return null;
                        var mapped = mojang == null ? null : mojang.getMethod(method, desc, 0);
                        var id = fab == null ? "" : name(fab.getMethod(method, desc));
                        var s = forge == null ? "" : name(forge.getMethod(method, desc));
                        member("m", method, desc, mapped, id, s);
                        return null;
                    }
                    private void member(String kind, String src, String desc, MemberMappingView mapped,
                                        String id, String srg) {
                        String name = mapped != null ? mapped.getSrcName() : stable.getOrDefault(id, id);
                        // No bridge class can refer to a private synthetic lambda body.
                        // MCP 1.16.2 assigns two distinct ones the same SRG signature.
                        if (name.startsWith("lambda$")) srg = "";
                        if (name.isEmpty() && id.isEmpty() && srg.isEmpty()) return;
                        out.println(String.join("\t", "", kind, desc, src, name.isEmpty() ? src : name, id, srg));
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            }
            if (out.checkError()) throw new IOException("Could not write " + output);
        }
    }

    private static void remap(Path input, Path output, Path map, String from, String to,
                              Path... classpath) throws Exception {
        var builder = TinyRemapper.newRemapper().threads(4)
                .withMappings(TinyUtils.createTinyMappingProvider(map, from, to))
                .ignoreConflicts(true);
        if ("official".equals(from)) {
            // Mirror the runtime AT/access widener on the development client.
            builder.extraPostApplyVisitor((cls, next) -> new ClassVisitor(Opcodes.ASM9, next) {
                private String owner;
                @Override public void visit(int v, int access, String n, String sig, String parent, String[] itf) {
                    owner = n;
                    super.visit(v, access, n, sig, parent, itf);
                }
                @Override public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                    var method = super.visitMethod(access, name, desc, sig, ex);
                    // Old clients annotate synthetic enum constructor parameters as source parameters.
                    // Only the compiler view needs these mismatched annotations removed.
                    if (!"<init>".equals(name)) return method;
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override public void visitAnnotableParameterCount(int count, boolean visible) {}
                        @Override public AnnotationVisitor visitParameterAnnotation(int i, String d, boolean visible) {
                            return null;
                        }
                    };
                }
                @Override public FieldVisitor visitField(int access, String n, String d, String sig, Object value) {
                    if (owner.equals("net/minecraft/client/Options") && n.equals("keyMappings"))
                        access &= ~Opcodes.ACC_FINAL;
                    if ((owner.equals(IMAGE) && n.equals("pixels") && d.equals("J"))
                            || (owner.equals("net/minecraft/client/renderer/texture/TextureManager") && n.equals("byPath"))
                            || (owner.equals("net/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher")
                                && n.equals("renderers"))
                            || (owner.equals("net/minecraft/network/protocol/game/ServerboundCustomPayloadPacket")
                                && (n.equals("identifier") || n.equals("data"))))
                        access = (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
                    return super.visitField(access, n, d, sig, value);
                }
            });
        }
        var engine = builder.build();
        Files.deleteIfExists(output);
        try (var out = new OutputConsumerPath.Builder(output).build()) {
            engine.readClassPath(classpath);
            engine.readInputs(input);
            engine.apply(out);
        } finally {
            engine.finish();
        }
    }

    public static void main(String[] args) throws Exception {
        Path[] p = Arrays.stream(args).map(Path::of).toArray(Path[]::new);
        switch (args[0]) {
            case "prepare" -> {
                boolean forge = args.length == 10;
                table(p[1], p[2], p[3], p[4], p[5], forge ? p[7] : null);
                remap(p[2], p[6], p[1], "official", "named");
                if (forge) remap(p[8], p[9], p[1], "srg", "named");
            }
            case "release" -> remap(p[1], p[2], p[3], "named", args[4], Arrays.copyOfRange(p, 5, p.length));
            default -> throw new IllegalArgumentException("Expected prepare or release");
        }
    }
}
