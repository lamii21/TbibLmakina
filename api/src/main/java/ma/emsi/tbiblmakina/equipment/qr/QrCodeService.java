package ma.emsi.tbiblmakina.equipment.qr;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * QR codes des équipements (EF-04). Contenu : {@code <portail>/q/<qrToken>}. Le jeton ne révèle
 * ni l'identifiant interne ni le code de l'équipement (ADR 0006).
 */
@Service
@EnableConfigurationProperties(PortalProperties.class)
public class QrCodeService {

    /** Niveau M (15 % de redondance) : bon compromis densité / tolérance aux étiquettes salies. */
    private static final Map<EncodeHintType, Object> HINTS = Map.of(
            EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN, 1,
            EncodeHintType.CHARACTER_SET, "UTF-8");

    private final String baseUrl;

    public QrCodeService(PortalProperties properties) {
        String url = properties.baseUrl().trim();
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public String urlFor(String qrToken) {
        return baseUrl + "/q/" + qrToken;
    }

    public BitMatrix matrix(String content) {
        try {
            return new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, HINTS);
        } catch (WriterException e) {
            throw new IllegalStateException("Cannot encode QR code", e);
        }
    }

    /** Image PNG du QR, {@code sizePx} pixels de côté environ (modules entiers, sans flou). */
    public byte[] png(String content, int sizePx) {
        BitMatrix matrix = matrix(content);
        int scale = Math.max(1, sizePx / matrix.getWidth());
        int size = matrix.getWidth() * scale;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_BYTE_BINARY);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                image.setRGB(x, y, matrix.get(x / scale, y / scale) ? 0x000000 : 0xFFFFFF);
            }
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
