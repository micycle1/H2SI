package com.github.micycle1.h2si;

import static java.lang.Math.PI;
import static java.lang.Math.sqrt;
import static net.jafama.FastMath.atan;
import static net.jafama.FastMath.atan2;
import static net.jafama.FastMath.cos;
import static net.jafama.FastMath.sin;

import org.apache.commons.numbers.complex.Complex;

/**
 * The H2SI (<i>Hilbert square, super-importance</i>) perceptual colour space.
 *
 * <p>
 * This implementation is based on the paper "H2SI – A New Perceptual Colour
 * Space" by Michael Nölle, Martin Suda, and Winfried Boxleitner. The colour
 * space provides a metric that closely aligns with human colour perception
 * while maintaining mathematical properties suitable for algorithmic image
 * processing.
 * </p>
 *
 * <p>
 * An H2SI colour is a unit vector of three complex numbers. Each operation is
 * available in two equivalent forms: on an array of three {@link Complex}
 * numbers, and (faster) on an array of their six real and imaginary parts,
 * ordered <code>[re1, im1, re2, im2, re3, im3]</code>.
 * </p>
 *
 * <p>
 * H2SI is reached via HSI (hue, saturation, intensity), as defined by the paper.
 * Hue is in radians and runs red → blue → green, the reverse of the usual
 * HSL/HSV direction, so HSI values should be converted to and from RGB using
 * {@link #rgbToHsi(double, double, double) rgbToHsi} and
 * {@link #hsiToRgb(double, double, double) hsiToRgb}.
 * </p>
 *
 * @author Michael Carleton
 */
public final class H2SI {

	private static final double TWO_PI = 2 * PI;

	private H2SI() {
	}

	/**
	 * Converts an RGB colour to HSI (hue, saturation, intensity).
	 *
	 * @param r The red component, within the range [0, 1].
	 * @param g The green component, within the range [0, 1].
	 * @param b The blue component, within the range [0, 1].
	 * @return An array of [H, S, I], where H is within [0, 2π) and S and I are
	 *         within [0, 1].
	 * @throws IllegalArgumentException if a component is outside its range
	 */
	public static double[] rgbToHsi(double r, double g, double b) {
		checkUnitRange("Red", r);
		checkUnitRange("Green", g);
		checkUnitRange("Blue", b);

		double x = Math.min(Math.min(r, g), b);
		double y = Math.max(Math.max(r, g), b);
		double I = (x + y) / 2.0;
		double S = y - x;
		double c1 = r - (g + b) / 2.0;
		double c2 = (sqrt(3) * (b - g)) / 2.0;

		return new double[] { hue(c2, c1), S, I };
	}

	/**
	 * Converts an HSI (hue, saturation, intensity) colour to RGB. This is the
	 * inverse of {@link #rgbToHsi(double, double, double) rgbToHsi}.
	 * <p>
	 * Some HSI colours, including some produced by interpolation, are too saturated
	 * for their intensity to exist in RGB. These are desaturated to the nearest
	 * saturation that does, retaining their hue and intensity.
	 *
	 * @param H The hue component, in radians.
	 * @param S The saturation component, within the range [0, 1].
	 * @param I The intensity component, within the range [0, 1].
	 * @return An array of [r, g, b], each within the range [0, 1].
	 * @throws IllegalArgumentException if a component is outside its range
	 */
	public static double[] hsiToRgb(double H, double S, double I) {
		checkHsi(H, S, I);
		S = Math.min(S, 2 * Math.min(I, 1 - I)); // the most saturated RGB colour at this intensity

		// Unscaled channels having the given hue
		double r = cos(H);
		double g = cos(H + TWO_PI / 3);
		double b = cos(H - TWO_PI / 3);

		// Rescale so that max - min = S and (max + min) / 2 = I
		double min = Math.min(Math.min(r, g), b);
		double max = Math.max(Math.max(r, g), b);
		double scale = S / (max - min);
		double offset = I - scale * (max + min) / 2;

		return new double[] { clamp(r * scale + offset), clamp(g * scale + offset), clamp(b * scale + offset) };
	}

	/**
	 * Converts HSI (hue, saturation, intensity) colour values into their H2SI
	 * colour space representation, comprising a complex number triplet.
	 *
	 * @param H The hue component, in radians.
	 * @param S The saturation component, within the range [0, 1].
	 * @param I The intensity component, within the range [0, 1].
	 * @return An array of three complex numbers that represent the H2SI value.
	 * @throws IllegalArgumentException if a component is outside its range
	 */
	public static Complex[] hsiToH2si(double H, double S, double I) {
		checkHsi(H, S, I);

		// First complex number: sqrt(1 - S/2) * exp(j * arctan(sqrt((1-I)/I)))
		Complex first = Complex.ofCartesian(sqrt(1 - S / 2), 0).multiply(Complex.I.multiply(atan(sqrt((1 - I) / I))).exp());

		// Second complex number: sqrt(S/2) * cos(2H) * exp(-jH)
		Complex second = Complex.ofCartesian(sqrt(S / 2) * cos(2 * H), 0).multiply(Complex.I.multiply(-H).exp());

		// Third complex number: sqrt(S/2) * sin(2H) * exp(jH)
		Complex third = Complex.ofCartesian(sqrt(S / 2) * sin(2 * H), 0).multiply(Complex.I.multiply(H).exp());

		return new Complex[] { first, second, third };
	}

	/**
	 * Converts an H2SI colour into HSI (hue, saturation, intensity) components.
	 *
	 * @param h2si The three complex numbers of the H2SI colour, having unit length.
	 * @return An array of [H, S, I], where H is within [0, 2π) and S and I are
	 *         within [0, 1].
	 * @throws IllegalArgumentException if there are not three complex numbers
	 */
	public static double[] h2siToHsi(Complex... h2si) {
		checkLength(h2si.length, 3);
		return h2siRealsToHsi(toReals(h2si));
	}

	/**
	 * Interpolates between two H2SI colours. The colours are blended linearly and
	 * the result is rescaled to unit length, since H2SI colours are unit vectors.
	 *
	 * @param h2siA The colour at <code>t=0</code>.
	 * @param h2siB The colour at <code>t=1</code>.
	 * @param t     The interpolation fraction, within the range [0, 1].
	 * @return The interpolated H2SI colour, having unit length.
	 * @throws IllegalArgumentException if a colour does not have three complex
	 *                                  numbers, or <code>t</code> is outside its
	 *                                  range
	 */
	public static Complex[] interpolateH2si(Complex[] h2siA, Complex[] h2siB, double t) {
		checkLength(h2siA.length, 3);
		checkLength(h2siB.length, 3);
		double[] c = interpolateH2siReals(toReals(h2siA), toReals(h2siB), t);
		return new Complex[] { Complex.ofCartesian(c[0], c[1]), Complex.ofCartesian(c[2], c[3]), Complex.ofCartesian(c[4], c[5]) };
	}

	/**
	 * Measures the distance between two H2SI colours, as the angle between their
	 * vectors. Black and white are π/2 apart.
	 * <p>
	 * This is the most direct path between the colours. It is close to the paper's
	 * geodesic distance for similar colours, and shorter than it for colours that
	 * are far apart.
	 *
	 * @param h2siA The first colour.
	 * @param h2siB The second colour.
	 * @return The distance, in radians; 0 if the colours are the same.
	 * @throws IllegalArgumentException if a colour does not have three complex
	 *                                  numbers
	 */
	public static double distanceH2si(Complex[] h2siA, Complex[] h2siB) {
		checkLength(h2siA.length, 3);
		checkLength(h2siB.length, 3);
		return distanceH2siReals(toReals(h2siA), toReals(h2siB));
	}

	/**
	 * Converts HSI (hue, saturation, intensity) colour values into the
	 * 6-dimensional real form of their H2SI colour space representation. This is a
	 * faster equivalent of {@link #hsiToH2si(double, double, double) hsiToH2si}.
	 *
	 * @param H The hue component, in radians.
	 * @param S The saturation component, within the range [0, 1].
	 * @param I The intensity component, within the range [0, 1].
	 * @return An array of the six H2SI components, ordered
	 *         <code>[re1, im1, re2, im2, re3, im3]</code>.
	 * @throws IllegalArgumentException if a component is outside its range
	 */
	public static double[] hsiToH2siReals(double H, double S, double I) {
		checkHsi(H, S, I);

		// Performance note: This optimised version uses 4 sqrt calls, 1 cos call and 1
		// sin call.

		double sqrtTerm1 = sqrt(1 - S / 2);
		double sqrtTerm2 = sqrt(S / 2);

		// For first complex number:
		// cos(atan(sqrt((1-I)/I))) = sqrt(I)
		// sin(atan(sqrt((1-I)/I))) = sqrt(1 - I)
		// This avoids dividing by I, which is 0 for black.
		double first_real = sqrtTerm1 * sqrt(I);
		double first_imag = sqrtTerm1 * sqrt(1 - I);

		// For second and third complex numbers
		// Pre-calculate H terms (only need one sin and cos call)
		double cosH = cos(H);
		double sinH = sin(H);

		// Use double angle formulas:
		// cos(2H) = cos²(H) - sin²(H)
		// sin(2H) = 2sin(H)cos(H)
		double cos2H = cosH * cosH - sinH * sinH;
		double sin2H = 2 * sinH * cosH;

		// For second complex number:
		// cos(-H) = cos(H)
		// sin(-H) = -sin(H)
		double second_real = sqrtTerm2 * cos2H * cosH;
		double second_imag = -sqrtTerm2 * cos2H * sinH;

		// For third complex number:
		double third_real = sqrtTerm2 * sin2H * cosH;
		double third_imag = sqrtTerm2 * sin2H * sinH;

		return new double[] { first_real, first_imag, second_real, second_imag, third_real, third_imag };
	}

	/**
	 * Converts the 6-dimensional real form of an H2SI colour into HSI (hue,
	 * saturation, intensity) components.
	 *
	 * @param components The six H2SI components, having unit length, ordered
	 *                   <code>[re1, im1, re2, im2, re3, im3]</code>.
	 * @return An array of [H, S, I], where H is within [0, 2π) and S and I are
	 *         within [0, 1].
	 * @throws IllegalArgumentException if there are not six components
	 */
	public static double[] h2siRealsToHsi(double[] components) {
		checkLength(components.length, 6);

		double x1_real = components[0]; // x1_imag is not needed
		double x2_real = components[2], x2_imag = components[3];
		double x3_real = components[4], x3_imag = components[5];

		// Calculate absolute values squared
		double x2_abs_sq = x2_real * x2_real + x2_imag * x2_imag;
		double x3_abs_sq = x3_real * x3_real + x3_imag * x3_imag;

		double S = 2 * (x2_abs_sq + x3_abs_sq);
		double I = (x1_real * x1_real) / (1 - S / 2);
		double H = hue(x3_real + x2_imag, x2_real + x3_imag);

		// Clamp values in case of slight overflow
		return new double[] { H, clamp(S), clamp(I) };
	}

	/**
	 * Interpolates between two H2SI colours in their 6-dimensional real form. The
	 * colours are blended linearly and the result is rescaled to unit length, since
	 * H2SI colours are unit vectors.
	 *
	 * @param realsA The colour at <code>t=0</code>.
	 * @param realsB The colour at <code>t=1</code>.
	 * @param t      The interpolation fraction, within the range [0, 1].
	 * @return The interpolated H2SI components, having unit length.
	 * @throws IllegalArgumentException if a colour does not have six components, or
	 *                                  <code>t</code> is outside its range
	 */
	public static double[] interpolateH2siReals(double[] realsA, double[] realsB, double t) {
		checkLength(realsA.length, 6);
		checkLength(realsB.length, 6);
		checkUnitRange("t", t);

		double[] result = new double[6];
		double oneMinusT = 1.0 - t;

		// Linear interpolation for each component
		double lengthSq = 0;
		for (int i = 0; i < 6; i++) {
			result[i] = realsA[i] * oneMinusT + realsB[i] * t;
			lengthSq += result[i] * result[i];
		}

		// Rescale to unit length
		double scale = 1 / sqrt(lengthSq);
		for (int i = 0; i < 6; i++) {
			result[i] *= scale;
		}

		return result;
	}

	/**
	 * Measures the distance between two H2SI colours in their 6-dimensional real
	 * form. See {@link #distanceH2si(Complex[], Complex[]) distanceH2si}.
	 *
	 * @param realsA The first colour.
	 * @param realsB The second colour.
	 * @return The distance, in radians; 0 if the colours are the same.
	 * @throws IllegalArgumentException if a colour does not have six components
	 */
	public static double distanceH2siReals(double[] realsA, double[] realsB) {
		checkLength(realsA.length, 6);
		checkLength(realsB.length, 6);

		// Equivalent to acos(A·B), but accurate for similar colours too
		double differenceSq = 0;
		double sumSq = 0;
		for (int i = 0; i < 6; i++) {
			double difference = realsA[i] - realsB[i];
			double sum = realsA[i] + realsB[i];
			differenceSq += difference * difference;
			sumSq += sum * sum;
		}
		return 2 * atan2(sqrt(differenceSq), sqrt(sumSq));
	}

	private static double[] toReals(Complex[] c) {
		return new double[] { c[0].getReal(), c[0].getImaginary(), c[1].getReal(), c[1].getImaginary(), c[2].getReal(),
				c[2].getImaginary() };
	}

	/** Computes atan2(y, x), shifted to be within [0, 2π). */
	private static double hue(double y, double x) {
		double H = atan2(y, x);
		if (H < 0) {
			H += TWO_PI;
			if (H >= TWO_PI) { // a tiny negative angle rounds up to 2π
				H = 0;
			}
		}
		return H;
	}

	private static double clamp(double value) {
		return value > 1 ? 1 : value < 0 ? 0 : value;
	}

	private static void checkHsi(double H, double S, double I) {
		if (Double.isNaN(H) || Double.isInfinite(H)) {
			throw new IllegalArgumentException("Hue must be finite, but was " + H + ".");
		}
		checkUnitRange("Saturation", S);
		checkUnitRange("Intensity", I);
	}

	private static void checkUnitRange(String name, double value) {
		if (!(value >= 0 && value <= 1)) { // also rejects NaN
			throw new IllegalArgumentException(name + " must be within [0, 1], but was " + value + ".");
		}
	}

	private static void checkLength(int length, int expected) {
		if (length != expected) {
			throw new IllegalArgumentException("Expected " + expected + " components, but was given " + length + ".");
		}
	}
}
