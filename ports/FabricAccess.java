import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import org.objectweb.asm.*;

/** Compile-time view of the loaders' declared public members. No changes to the game. */
class FabricAccess {
    public static void main(String[] args) throws Exception {
        Set<String> members = new HashSet<>();
        Set<String> owners = new HashSet<>();
        for (String line:Files.readAllLines(Path.of(args[0]))) {
            String[] key=line.split(" ");
            members.add(line);
            owners.add(key[0]);
            if (key.length==1 && key[0].contains("$"))
                owners.add(key[0].substring(0,key[0].lastIndexOf('$')));
        }
        try (ZipFile source=new ZipFile(args[1]);
             ZipOutputStream output=new ZipOutputStream(Files.newOutputStream(Path.of(args[2])))) {
            output.setLevel(0);
            for (ZipEntry entry:Collections.list(source.entries())) {
                String filename=entry.getName();
                if (!filename.endsWith(".class") || filename.startsWith("META-INF/")) continue;
                String owner=filename.substring(0,filename.length()-6);
                byte[] code;
                try (var in=source.getInputStream(entry)) { code=in.readAllBytes(); }
                if (owners.contains(owner)) {
                    ClassReader reader=new ClassReader(code);
                    ClassWriter writer=new ClassWriter(reader,0);
                    reader.accept(new ClassVisitor(Opcodes.ASM9,writer) {
                        int visibility(String name,int access) {
                            if (!members.contains(name)) return access;
                            return (access&~(Opcodes.ACC_PRIVATE|Opcodes.ACC_PROTECTED))|Opcodes.ACC_PUBLIC;
                        }
                        @Override public void visit(int v,int a,String name,String sig,String parent,String[] interfaces) {
                            super.visit(v,visibility(name,a),name,sig,parent,interfaces);
                        }
                        @Override public void visitInnerClass(String name,String outer,String inner,int a) {
                            super.visitInnerClass(name,outer,inner,visibility(name,a));
                        }
                        @Override public FieldVisitor visitField(int access,String name,String desc,String signature,Object value) {
                            if (members.contains(owner+" field "+name))
                                access=(access&~(Opcodes.ACC_PRIVATE|Opcodes.ACC_PROTECTED))|Opcodes.ACC_PUBLIC;
                            return super.visitField(access,name,desc,signature,value);
                        }
                        @Override public MethodVisitor visitMethod(int access,String name,String desc,
                                                               String sig,String[] exceptions) {
                            if (members.contains(owner+" "+name+" "+desc)) {
                                access=(access&~(Opcodes.ACC_PRIVATE|Opcodes.ACC_PROTECTED))|Opcodes.ACC_PUBLIC;
                            }
                            return super.visitMethod(access,name,desc,sig,exceptions);
                        }
                    },0);
                    code=writer.toByteArray();
                }
                output.putNextEntry(new ZipEntry(filename));
                output.write(code);
                output.closeEntry();
            }
        }
    }
}
