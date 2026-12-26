package be.greg.fidelite.vue;

import com.github.sarxos.webcam.Webcam;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.ReaderException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Lit la webcam et cherche des QR codes.
 * Tout se passe dans un thread à part, sinon la fenêtre se bloquerait.
 * Les résultats reviennent dans le thread de JavaFX grâce à Platform.runLater.
 */
class Camera {

    private static final int PAUSE_MS = 40;

    private final Consumer<Image> surImage;
    private final Consumer<String> surCode;
    private final Consumer<String> surErreur;
    private volatile boolean active;
    private Thread thread;

    Camera(Consumer<Image> surImage, Consumer<String> surCode, Consumer<String> surErreur) {
        this.surImage = surImage;
        this.surCode = surCode;
        this.surErreur = surErreur;
    }

    void demarrer() {
        active = true;
        thread = new Thread(this::lire, "camera");
        thread.setDaemon(true);
        thread.start();
    }

    void arreter() {
        active = false;
        try {
            thread.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void lire() {
        Webcam webcam = null;
        try {
            webcam = Webcam.getDefault();
            if (webcam == null) {
                envoyer(surErreur, "Aucune caméra trouvé");
                return;
            }
            webcam.setViewSize(plusGrandeTaille(webcam));
            webcam.open();
            while (active) {
                BufferedImage image = webcam.getImage();
                if (image != null) {
                    envoyer(surImage, convertir(image));
                    String code = decoder(image);
                    if (code != null) {
                        envoyer(surCode, code);
                    }
                }
                Thread.sleep(PAUSE_MS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            e.printStackTrace();
            envoyer(surErreur, "Impossible d'ouvrir la caméra");
        } finally {
            if (webcam != null) {
                webcam.close();
            }
        }
    }

    private <T> void envoyer(Consumer<T> destinataire, T valeur) {
        Platform.runLater(() -> {
            if (active) {
                destinataire.accept(valeur);
            }
        });
    }

    private static Dimension plusGrandeTaille(Webcam webcam) {
        Dimension meilleure = webcam.getViewSizes()[0];
        for (Dimension taille : webcam.getViewSizes()) {
            if (taille.width > meilleure.width) {
                meilleure = taille;
            }
        }
        return meilleure;
    }

    /** Le texte du QR code visible sur l'image, ou null s'il n'y en a pas. */
    private static String decoder(BufferedImage image) {
        try {
            var source = new BufferedImageLuminanceSource(image);
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
        } catch (ReaderException e) {
            return null;
        }
    }

    private static Image convertir(BufferedImage image) {
        int largeur = image.getWidth();
        int hauteur = image.getHeight();
        int[] pixels = image.getRGB(0,0,largeur,hauteur,null,0,largeur);
        WritableImage resultat = new WritableImage(largeur,hauteur);
        resultat.getPixelWriter().setPixels(0,0,largeur,hauteur, PixelFormat.getIntArgbInstance(),pixels,0,largeur);
        return resultat;
    }
}
