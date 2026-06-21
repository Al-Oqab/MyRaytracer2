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
    static final double GAMMA = 2.2;

    public static void main(String[] args) {
        int resX = 1024;
        int resY = 768;
        int[] pixels = new int[resX * resY];

        Camera cam = new Camera(new Vector3D(0, 0, 0), new Vector3D(0, 0, 1), 1.0, 0.75);

        List<SceneObject> scene = new ArrayList<>();

        // CSG-Differenz: rote Kugel minus gelbe Kugel
        SceneObject apfel = Quadric.sphere(new Vector3D(0, 0, 5), 1.0,
                new Material(new Vector3D(0.9, 0.1, 0.1), 0.35, 0.0));
        SceneObject biss = Quadric.sphere(new Vector3D(0.85, 0.85, 4.2), 0.7,
                new Material(new Vector3D(1.0, 0.85, 0.2), 0.4, 0.0));
        scene.add(new CSG(CSG.Op.DIFFERENCE, apfel, biss));

        // sehr glatte gruene Kugel -> kleines, scharfes Glanzlicht
        scene.add(Quadric.sphere(new Vector3D(-2.2, 0.4, 7), 1.0,
                new Material(new Vector3D(0.1, 0.8, 0.2), 0.10, 0.0)));

        // metallisches Ellipsoid -> farbiges Glanzlicht (Metalltrick)
        Quadric ell = Quadric.unitSphere(new Material(new Vector3D(0.95, 0.78, 0.4), 0.25, 1.0));
        ell.transform(Matrix4.translation(2.4, -0.2, 8).multiply(Matrix4.scaling(1.3, 0.7, 0.7)));
        scene.add(ell);

        // matter Boden (Halbraum-Quadrik), hohe roughness
        scene.add(Quadric.fromCoefficients(0, 0, 0, 0, 0, 0, 0, 1, 0, 3,
                new Material(new Vector3D(0.5, 0.5, 0.5), 0.9, 0.0)));

        List<Light> lights = new ArrayList<>();
        lights.add(new Light(new Vector3D(-4, 5, 1), new Vector3D(1.0, 1.0, 1.0), 90.0));

        for (int y = 0; y < resY; ++y) {
            for (int x = 0; x < resX; ++x) {
                Ray ray = cam.getRay(x, resY - y, resX, resY);
                Hit hit = nearestHit(scene, ray, 1e-4);
                if (hit != null) {
                    Vector3D linear = shade(hit, ray, lights); // lineare Lichtenergie
                    pixels[y * resX + x] = toRGB(linear);      // Gamma + nach 0..255
                } else {
                    pixels[y * resX + x] = 0x050510;
                }
            }
        }

        showImage(pixels, resX, resY);
    }

    /**
     * Cook-Torrance Microfacetten-Modell (Folie 116), gerechnet in linearem Lichtraum.
     *   ks = D * F * G          (Spiegelanteil)
     *   kd = (1 - ks)(1 - metalness)   (diffuser Anteil)
     *   Farbe = Lichtintensitaet * (N.L) * Lichtfarbe * (kd*albedo + ks)
     */
    static Vector3D shade(Hit hit, Ray ray, List<Light> lights) {
        Vector3D N = hit.normal;
        Vector3D V = ray.direction.mul(-1.0);   // Richtung zur Kamera (schon Laenge 1)
        Vector3D p = ray.pointAt(hit.s);

        double r = hit.material.roughness;
        double metalness = hit.material.metalness;
        Vector3D albedo = gammaToLinear(hit.material.albedo);

        // F0: Isolator 0.04, Metall = albedo, dazwischen linear (Metalltrick, Folie 114)
        Vector3D F0 = lerp(new Vector3D(0.04, 0.04, 0.04), albedo, metalness);

        Vector3D result = new Vector3D(0, 0, 0);
        for (Light light : lights) {
            Vector3D toLight = light.position.sub(p);
            double distance = toLight.magnitude();
            Vector3D L = toLight.normalize();
            Vector3D H = V.add(L).normalize();      // Halbvektor

            double NdotL = N.dot(L);
            if (NdotL <= 0) continue;               // Licht von hinten -> kein Beitrag
            double NdotV = Math.max(1e-4, N.dot(V));
            double NdotH = Math.max(0.0, N.dot(H));

            double D = distributionGGX(NdotH, r);
            Vector3D F = fresnelSchlick(NdotV, F0);
            double G = geometrySmith(NdotV, NdotL, r);

            Vector3D ks = F.mul(D * G);             // D * F * G (F ist ein Vektor)
            Vector3D kd = new Vector3D(             // (1 - ks)(1 - metalness) pro Kanal
                    (1 - ks.x) * (1 - metalness),
                    (1 - ks.y) * (1 - metalness),
                    (1 - ks.z) * (1 - metalness));
            Vector3D brdf = kd.mul(albedo).add(ks); // kd*albedo + ks

            double atten = light.intensity / (distance * distance + 1.0);
            Vector3D incoming = gammaToLinear(light.color).mul(NdotL * atten);
            result = result.add(incoming.mul(brdf));
        }
        return result;
    }

    // D: GGX-Verteilungsfunktion (Folie 103)
    static double distributionGGX(double NdotH, double roughness) {
        double a = roughness * roughness;
        double denom = NdotH * NdotH * (a - 1.0) + 1.0;
        return a / (Math.PI * denom * denom);
    }

    // F: Fresnel-Approximation nach Schlick (Folie 111), pro Kanal
    static Vector3D fresnelSchlick(double NdotV, Vector3D F0) {
        double f = Math.pow(1.0 - NdotV, 5.0);
        return new Vector3D(
                F0.x + (1 - F0.x) * f,
                F0.y + (1 - F0.y) * f,
                F0.z + (1 - F0.z) * f);
    }

    // G: Verschattung nach Smith mit Schlick-GGX (Folie 107)
    static double geometrySmith(double NdotV, double NdotL, double roughness) {
        return gSchlick(NdotL, roughness) * gSchlick(NdotV, roughness);
    }
    static double gSchlick(double Nw, double r) {
        return Nw / (Nw * (1 - r / 2.0) + r / 2.0);
    }

    // ---------- Gamma + Hilfsfunktionen ----------
    // gesehene Farbe -> lineare Energie:  intern = gesehen^2.2  (Folie 123)
    static Vector3D gammaToLinear(Vector3D c) {
        return new Vector3D(Math.pow(c.x, GAMMA), Math.pow(c.y, GAMMA), Math.pow(c.z, GAMMA));
    }
    // lineare Energie -> Anzeige:  anzeige = intern^(1/2.2)
    static int toRGB(Vector3D linear) {
        return (channel(linear.x) << 16) | (channel(linear.y) << 8) | channel(linear.z);
    }
    static int channel(double linear) {
        double g = Math.pow(Math.max(0.0, linear), 1.0 / GAMMA);
        return (int) (Math.min(1.0, g) * 255);
    }
    static Vector3D lerp(Vector3D a, Vector3D b, double t) {
        return a.mul(1 - t).add(b.mul(t));
    }

    static Hit nearestHit(List<SceneObject> scene, Ray ray, double minS) {
        Hit best = null;
        for (SceneObject obj : scene)
            for (Hit h : obj.intersect(ray))
                if (h.s > minS && (best == null || h.s < best.s)) best = h;
        return best;
    }

    static void showImage(int[] pixels, int resX, int resY) {
        MemoryImageSource mis = new MemoryImageSource(resX, resY,
                new DirectColorModel(24, 0xff0000, 0xff00, 0xff), pixels, 0, resX);
        mis.setAnimated(true);
        Image image = Toolkit.getDefaultToolkit().createImage(mis);
        JFrame frame = new JFrame("Ray Tracer - Aufgabe 2 (Cook-Torrance)");
        frame.add(new JLabel(new ImageIcon(image)));
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
        mis.newPixels();
    }
}