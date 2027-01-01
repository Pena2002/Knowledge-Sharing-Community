package com.pena.community.service;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.imageio.ImageIO;

public final class Certificate {
    private static void center(Graphics2D g,String text,int y,int size) {
        do {
            g.setFont(new Font("Dialog",Font.BOLD,size--));
        } while(g.getFontMetrics().stringWidth(text)>1430 && size>9);
        g.drawString(text,(1684-g.getFontMetrics().stringWidth(text))/2,y);
    }

    public static byte[] create(String heading,String name,String title,String score,String date,long key) throws IOException {
        var image=new BufferedImage(1684,1190,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x075e54));
        g.fillRect(0,0,1684,1190);
        g.setColor(new Color(0xfffdf6));
        g.fillRect(45,45,1594,1100);
        g.setColor(new Color(0xb47e30));
        g.setStroke(new BasicStroke(4));
        g.drawRect(68,68,1548,1054);
        center(g,"KnowledgeHub",212,48);
        g.drawLine(580,604,1104,604);
        g.setColor(new Color(0x075e54));
        center(g,heading,375,88);
        center(g,name,550,66);
        center(g,title,727,53);
        center(g,score,875,78);
        center(g,date+"     •     KH-"+key,1030,32);
        g.dispose();
        var jpeg=new ByteArrayOutputStream();
        ImageIO.write(image,"jpeg",jpeg);
        return wrap(jpeg);
    }

    private static void ascii(OutputStream out,String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] wrap(ByteArrayOutputStream jpeg) throws IOException {
        var out=new ByteArrayOutputStream();
        String draw="q 842 0 0 595 0 0 cm /Im Do Q\n";
        String[] objects={
            "<< /Type /Catalog /Pages 2 0 R >>",
            "<< /Type /Pages /Count 1 /Kids [3 0 R] >>",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 842 595] /Resources << /XObject << /Im 4 0 R >> >> /Contents 5 0 R >>",
            "<< /Type /XObject /Subtype /Image /Width 1684 /Height 1190 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "+jpeg.size()+" >>\nstream\n",
            "<< /Length "+draw.length()+" >>\nstream\n"+draw+"endstream"
        };
        ascii(out,"%PDF-1.4\n");
        String xref="xref\n0 6\n0000000000 65535 f \n";
        for(int i=0;i<objects.length;i++){
            xref+=String.format(Locale.ROOT,"%010d 00000 n \n",out.size());
            ascii(out,(i+1)+" 0 obj\n"+objects[i]);
            if(i==3){jpeg.writeTo(out);ascii(out,"\nendstream");}
            ascii(out,"\nendobj\n");
        }
        ascii(out,xref+"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n"+out.size()+"\n%%EOF\n");
        return out.toByteArray();
    }
}
