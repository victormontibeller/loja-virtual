import com.loja.virtual.config.LojaProperties;
import com.loja.virtual.service.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.io.*;
import java.util.Random;
import javax.imageio.*;
import org.springframework.web.multipart.MultipartFile;
public class MediaAuditProbe {
 record Upload(byte[] data) implements MultipartFile {
  public String getName(){return "arquivo";}
  public String getOriginalFilename(){return "synthetic.jpg";}
  public String getContentType(){return "image/jpeg";}
  public boolean isEmpty(){return data.length==0;}
  public long getSize(){return data.length;}
  public byte[] getBytes(){return data;}
  public InputStream getInputStream(){return new ByteArrayInputStream(data);}
  public void transferTo(File f)throws IOException{Files.write(f.toPath(),data);}
 }
 public static void main(String[] args)throws Exception{
  var img = new BufferedImage(4000,4000,BufferedImage.TYPE_INT_RGB);
  var random = new Random(20261020);
  for(int y=0;y<4000;y++) for(int x=0;x<4000;x++) img.setRGB(x,y,random.nextInt(0x1000000));
  var bytes = new ByteArrayOutputStream();
  var writer = ImageIO.getImageWritersByFormatName("JPEG").next();
  var p = writer.getDefaultWriteParam();
  p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);p.setCompressionQuality(0.1f);
  try(var out=ImageIO.createImageOutputStream(bytes)){writer.setOutput(out);writer.write(null,new IIOImage(img,null,null),p);}finally{writer.dispose();}
  var cfg=new LojaProperties();cfg.setMediaDir(Files.createTempDirectory("loja-media-audit-").toString());
  var media=new MediaService(cfg,new AcessoService(){@Override public void admin(){}});
  String url=media.salvar(new Upload(bytes.toByteArray()));
  long png=Files.size(Path.of(cfg.getMediaDir(),Path.of(url).getFileName().toString()));
  System.out.println("AUDIT MEDIA source JPEG bytes="+bytes.size()+", stored/response PNG bytes="+png+", expansion="+String.format("%.1f",(double)png/bytes.size())+"x");
 }
}
