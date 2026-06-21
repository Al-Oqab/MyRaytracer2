import java.util.ArrayList;
import java.util.List;

/**
 * Kugel aus Aufgabe 1, jetzt als SceneObject.
 * Mathematisch ist die Kugel eine Quadrik; wir behalten sie als
 * Spezialfall, weil ihre Schnittberechnung etwas guenstiger ist.
 */
public class Sphere implements SceneObject {
    public Vector3D center;
    public double radius;
    public Material material;

    public Sphere(Vector3D center, double radius, Material material) {
        this.center = center;
        this.radius = radius;
        this.material = material;
    }

    @Override
    public List<Hit> intersect(Ray ray) {
        List<Hit> hits = new ArrayList<>();
        Vector3D oc = ray.origin.sub(center);

        double a = ray.direction.dot(ray.direction); // = 1, da normalisiert
        double b = 2.0 * oc.dot(ray.direction);
        double c = oc.dot(oc) - radius * radius;

        double disc = b * b - 4 * a * c;
        if (disc < 0) return hits;

        double sqrtDisc = Math.sqrt(disc);
        double signB = (b >= 0) ? 1.0 : -1.0;        // stabile Loesung (Folie 43)
        double k = -0.5 * (b + signB * sqrtDisc);
        double s1 = c / k;
        double s2 = k / a;

        double near = Math.min(s1, s2), far = Math.max(s1, s2);
        hits.add(makeHit(ray, near));
        hits.add(makeHit(ray, far));
        return hits;
    }

    private Hit makeHit(Ray ray, double s) {
        Vector3D p = ray.pointAt(s);
        Vector3D n = getNormal(p);
        boolean entering = ray.direction.dot(n) < 0;
        return new Hit(s, n, material, entering);
    }

    public Vector3D getNormal(Vector3D hitPoint) {
        return hitPoint.sub(center).mul(1.0 / radius);
    }

    @Override
    public boolean isInside(Vector3D p) {
        Vector3D d = p.sub(center);
        return d.dot(d) < radius * radius; // |p - c|^2 < r^2
    }
}