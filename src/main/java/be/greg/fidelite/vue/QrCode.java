package be.greg.fidelite.vue;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.nio.file.Path;

/** Transforme un texte en image de QR code. */
public final class QrCode {

    public static Image image(String texte, int taille) {
        BitMatrix pixels = pixels(texte, taille);
        WritableImage image = new WritableImage(taille, taille);
        for (int y = 0; y < taille; y++) {
            for (int x = 0; x < taille; x++) {
                image.getPixelWriter().setColor(x, y, pixels.get(x, y) ? Color.BLACK : Color.WHITE);
            }
        }
        return image;
    }

    /** Enregistre le QR code dans un fichier PNG. */
    public static void enregistrer(String texte, int taille, Path fichier) throws IOException {
        MatrixToImageWriter.writeToPath(pixels(texte, taille), "PNG", fichier);
    }

    private static BitMatrix pixels(String texte, int taille) {
        try {
            return new QRCodeWriter().encode(texte, BarcodeFormat.QR_CODE, taille, taille);
        } catch (WriterException e) {
            throw new IllegalStateException("Impossible de créer le QR code", e);
        }
    }

    private QrCode() {
    }
}
