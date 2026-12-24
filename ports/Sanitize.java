import net.minecraftforge.srgutils.IMappingFile;
import java.io.File;
import java.nio.file.Path;

/** Feed the installer's own conversion the already verified, local mapping file. */
class Sanitize {
    public static void main(String[] args) throws Exception {
        IMappingFile.load(new File(args[0])).write(Path.of(args[1]),IMappingFile.Format.TSRG,false);
    }
}
