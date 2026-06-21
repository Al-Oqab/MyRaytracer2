import java.awt.Image;
import java.awt.Toolkit;
import java.awt.image.DirectColorModel;
import java.awt.image.MemoryImageSource;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import java.util.ArrayList;
import java.util.List;

public class MeinHyperRaytracer {
    public static void main(String[] args) {
        int resX = 1024;
        int resY = 768;
        int[] pixels = new int[resX * resY];

        Camera cam = new Camera(new Vector3D(0, 0, 0), new Vector3D(0, 0, 1), 1.0, 0.75);

        // --- Szene: alles sind SceneObjects, egal ob Sphere oder Quadric ---
        List<SceneObject> scene = new ArrayList<>();

        // 1) CSG-DIFFERENZ: rote Kugel minus gelbe Kugel -> "Biss" herausgeschnitten
        SceneObject apfel = Quadric.sphere(new Vector3D(0, 0, 5), 1.0,
                new Material(new Vector3D(1.0, 0.1, 0.1)));
        SceneObject biss  = Quadric.sphere(new Vector3D(0.85, 0.85, 4.2), 0.7,
                new Material(new Vector3D(1.0, 0.9, 0.2))); // gelb -> sichtbar in der Hoehlung
        scene.add(new CSG(CSG.Op.DIFFERENCE, apfel, biss));

        // 2) Kugel als transformierte Quadrik (Einheitskugel skaliert + verschoben)
        scene.add(Quadric.sphere(new Vector3D(2, 1, 8), 1.0, new Material(new Vector3D(0, 1, 0))));

        // 3) Ellipsoid: Einheitskugel ungleichmaessig skaliert -> zeigt Transformation + Normale
        Quadric ellipsoid = Quadric.unitSphere(new Material(new Vector3D(0.2, 0.4, 1.0)));
        ellipsoid.transform(Matrix4.translation(-2, -0.5, 6)
                .multiply(Matrix4.scaling(1.3, 0.6, 0.6)));
        scene.add(ellipsoid);

        // 4) Boden als Quadrik-Halbraum: Ebene y = -1.5  (h=1, j=3 -> 2*1*y + 3 = 0)
        scene.add(Quadric.fromCoefficients(0, 0, 0, 0, 0, 0, 0, 1, 0, 3,
                new Material(new Vector3D(0.6, 0.6, 0.6))));

        Light light = new Light(new Vector3D(-2, 2, 0), new Vector3D(1, 1, 1));

        for (int y = 0; y < resY; ++y) {
            for (int x = 0; x < resX; ++x) {
                Ray ray = cam.getRay(x, resY - y, resX, resY);
                Hit hit = nearestHit(scene, ray, 1e-4);

                if (hit != null) {
                    Vector3D p = ray.pointAt(hit.s);
                    Vector3D n = hit.normal;

                    Vector3D lightDir = light.position.sub(p);
                    double distance = lightDir.magnitude();
                    lightDir = lightDir.normalize();

                    double cosAlpha = Math.max(0, n.dot(lightDir));          // Lambert
                    double attenuation = 1.0 / (distance * distance + 1.0);  // 1/(d^2+1)
                    double intensity = cosAlpha * attenuation * 60.0;        // Sichtbarkeits-Faktor

                    Vector3D albedo = hit.material.albedo;
                    int r = (int) Math.min(255, albedo.x * light.color.x * intensity * 255);
                    int g = (int) Math.min(255, albedo.y * light.color.y * intensity * 255);
                    int b = (int) Math.min(255, albedo.z * light.color.z * intensity * 255);
                    pixels[y * resX + x] = (r << 16) | (g << 8) | b;
                } else {
                    pixels[y * resX + x] = 0x050510; // Hintergrund
                }
            }
        }

        showImage(pixels, resX, resY);
    }

    /** Naechster Treffer ueber alle Objekte (s > minS, um Selbsttreffer zu vermeiden). */
    static Hit nearestHit(List<SceneObject> scene, Ray ray, double minS) {
        Hit best = null;
        for (SceneObject obj : scene) {
            for (Hit h : obj.intersect(ray)) {
                if (h.s > minS && (best == null || h.s < best.s)) best = h;
            }
        }
        return best;
    }

    static void showImage(int[] pixels, int resX, int resY) {
        MemoryImageSource mis = new MemoryImageSource(resX, resY,
                new DirectColorModel(24, 0xff0000, 0xff00, 0xff), pixels, 0, resX);
        mis.setAnimated(true);
        Image image = Toolkit.getDefaultToolkit().createImage(mis);
        JFrame frame = new JFrame("Ray Tracer - Aufgabe 2");
        frame.add(new JLabel(new ImageIcon(image)));
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
        mis.newPixels();
    }
}