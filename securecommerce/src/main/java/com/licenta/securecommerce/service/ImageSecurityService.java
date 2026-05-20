package com.licenta.securecommerce.service;

import org.springframework.stereotype.Service;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class ImageSecurityService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    public byte[] sanitizeImage(byte[] originalBytes) throws IOException {

        if (originalBytes.length > MAX_FILE_SIZE) {
            throw new SecurityException("Fișierul depășește limita de securitate de 5MB.");
        }


        if (!isImageSignatureValid(originalBytes)) {
            throw new SecurityException("Tentativă de upload malițios: Semnătura fișierului nu este validă.");
        }

        try (ByteArrayInputStream bais = new ByteArrayInputStream(originalBytes)) {

            BufferedImage originalImage = ImageIO.read(bais);

            if (originalImage == null) {
                throw new SecurityException("Fișierul este corupt sau conține un format periculos.");
            }

            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ImageIO.write(originalImage, "png", baos);
                return baos.toByteArray();
            }
        }
    }


    private boolean isImageSignatureValid(byte[] bytes) {
        if (bytes == null || bytes.length < 8) return false;


        boolean isPNG = (bytes[0] == (byte) 0x89 && bytes[1] == (byte) 0x50 &&
                bytes[2] == (byte) 0x4E && bytes[3] == (byte) 0x47);


        boolean isJPEG = (bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xD8 &&
                bytes[2] == (byte) 0xFF);

        return isPNG || isJPEG;
    }
}