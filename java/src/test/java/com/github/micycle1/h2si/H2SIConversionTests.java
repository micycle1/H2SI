package com.github.micycle1.h2si;

import static java.lang.Math.sqrt;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.ThreadLocalRandom;

import org.apache.commons.numbers.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class H2SIConversionTests {

	private static final double TOLERANCE = 1e-10;
	private static final int N = 100_000;

	/**
	 * Tests the round-trip conversion of random HSI values to 3-component H2SI
	 * complex numbers and back to HSI values.
	 */
	@Test
	void testRandomRoundTripComplexes() {
		for (int i = 0; i < N; i++) {
			double H = 2 * Math.PI * ThreadLocalRandom.current().nextDouble(); // Hue 0 to 2π
			double S = ThreadLocalRandom.current().nextDouble(); // Saturation 0 to 1
			double I = ThreadLocalRandom.current().nextDouble(); // Intensity 0 to 1

			Complex[] complexes = H2SI.hsiToH2si(H, S, I);
			double[] result = H2SI.h2siToHsi(complexes);

			assertEquals(H, result[0], TOLERANCE, "Hue should be approximately equal");
			assertEquals(S, result[1], TOLERANCE, "Saturation should be approximately equal");
			assertEquals(I, result[2], TOLERANCE, "Intensity should be approximately equal");
		}
	}

	/**
	 * Tests the round-trip conversion of random HSI values to six-dimensional real
	 * colour space component arrays and back to HSI values.
	 */
	@Test
	void testRandomRoundTripComponents() {
		for (int i = 0; i < N; i++) {
			double H = 2 * Math.PI * ThreadLocalRandom.current().nextDouble(); // Hue 0 to 2π
			double S = ThreadLocalRandom.current().nextDouble(); // Saturation 0 to 1
			double I = ThreadLocalRandom.current().nextDouble(); // Intensity 0 to 1

			double[] components = H2SI.hsiToH2siReals(H, S, I);
			double[] result = H2SI.h2siRealsToHsi(components);

			assertEquals(H, result[0], TOLERANCE, "Hue should be approximately equal");
			assertEquals(S, result[1], TOLERANCE, "Saturation should be approximately equal");
			assertEquals(I, result[2], TOLERANCE, "Intensity should be approximately equal");
		}
	}

	/**
	 * Tests for equivalence between the H2SI space as expressed as a 3d complex,
	 * and 6d real.
	 */
	@Test
	void testComplexesRealsEquivalence() {
		for (int i = 0; i < N; i++) {
			double H = 2 * Math.PI * ThreadLocalRandom.current().nextDouble(); // Hue 0 to 2π
			double S = ThreadLocalRandom.current().nextDouble(); // Saturation 0 to 1
			double I = ThreadLocalRandom.current().nextDouble(); // Intensity 0 to 1

			Complex[] complexes = H2SI.hsiToH2si(H, S, I);
			double[] components = H2SI.hsiToH2siReals(H, S, I);

			assertEquals(complexes[0].getReal(), components[0], TOLERANCE);
			assertEquals(complexes[0].getImaginary(), components[1], TOLERANCE);
			assertEquals(complexes[1].getReal(), components[2], TOLERANCE);
			assertEquals(complexes[1].getImaginary(), components[3], TOLERANCE);
			assertEquals(complexes[2].getReal(), components[4], TOLERANCE);
			assertEquals(complexes[2].getImaginary(), components[5], TOLERANCE);

			double[] resultFromComplexes = H2SI.h2siToHsi(complexes);
			double[] resultFromComponents = H2SI.h2siRealsToHsi(components);

			assertArrayEquals(resultFromComplexes, resultFromComponents, TOLERANCE, "Results from complexes and components should be equivalent");
		}
	}

	/**
	 * Test whether interpolating in complex and reals forms yields the same result.
	 */
	@Test
	void testInterpolationEquivalence() {
		for (int i = 0; i < N; i++) {
			double H = 2 * Math.PI * ThreadLocalRandom.current().nextDouble(); // Hue 0 to 2π
			double S = ThreadLocalRandom.current().nextDouble(); // Saturation 0 to 1
			double I = ThreadLocalRandom.current().nextDouble(); // Intensity 0 to 1

			double H2 = 2 * Math.PI * ThreadLocalRandom.current().nextDouble(); // Hue 0 to 2π
			double S2 = ThreadLocalRandom.current().nextDouble(); // Saturation 0 to 1
			double I2 = ThreadLocalRandom.current().nextDouble(); // Intensity 0 to 1

			Complex[] complexes = H2SI.hsiToH2si(H, S, I);
			double[] components = H2SI.hsiToH2siReals(H, S, I);
			Complex[] complexes2 = H2SI.hsiToH2si(H2, S2, I2);
			double[] components2 = H2SI.hsiToH2siReals(H2, S2, I2);

			double t = ThreadLocalRandom.current().nextDouble();

			Complex[] iComplexes = H2SI.interpolateH2si(complexes, complexes2, t);
			double[] iComponents = H2SI.interpolateH2siReals(components, components2, t);

			assertEquals(iComplexes[0].getReal(), iComponents[0], TOLERANCE);
			assertEquals(iComplexes[0].getImaginary(), iComponents[1], TOLERANCE);
			assertEquals(iComplexes[1].getImaginary(), iComponents[3], TOLERANCE);
			assertEquals(iComplexes[1].getReal(), iComponents[2], TOLERANCE);
			assertEquals(iComplexes[2].getReal(), iComponents[4], TOLERANCE);
			assertEquals(iComplexes[2].getImaginary(), iComponents[5], TOLERANCE);

			double lengthSq = 0;
			for (double c : iComponents) {
				lengthSq += c * c;
			}
			assertEquals(1, lengthSq, TOLERANCE, "Interpolated colours should have unit length");
		}
	}

	/**
	 * Tests that black and white (the limits of intensity) convert to finite,
	 * correct components in both forms.
	 */
	@Test
	void testBlackAndWhite() {
		double[] black = { 0, 1, 0, 0, 0, 0 };
		double[] white = { 1, 0, 0, 0, 0, 0 };

		assertArrayEquals(black, H2SI.hsiToH2siReals(0, 0, 0), TOLERANCE);
		assertArrayEquals(white, H2SI.hsiToH2siReals(0, 0, 1), TOLERANCE);
		assertArrayEquals(black, toReals(H2SI.hsiToH2si(0, 0, 0)), TOLERANCE);
		assertArrayEquals(white, toReals(H2SI.hsiToH2si(0, 0, 1)), TOLERANCE);
	}

	/**
	 * Tests the midpoints of known colour pairs against their expected HSI values.
	 */
	@Test
	void testInterpolationMidpoints() {
		double[] black = H2SI.rgbToHsi(0, 0, 0);
		double[] white = H2SI.rgbToHsi(1, 1, 1);
		double[] red = H2SI.rgbToHsi(1, 0, 0);
		double[] green = H2SI.rgbToHsi(0, 1, 0);

		assertMidpoint(black, white, 0, 0.5);
		assertMidpoint(red, green, 10 / 13d, 0.5);
		assertMidpoint(red, white, 1 / 3d, 0.9);
	}

	private static void assertMidpoint(double[] hsiA, double[] hsiB, double expectedS, double expectedI) {
		double[] fromReals = H2SI.h2siRealsToHsi(H2SI.interpolateH2siReals(H2SI.hsiToH2siReals(hsiA[0], hsiA[1], hsiA[2]),
				H2SI.hsiToH2siReals(hsiB[0], hsiB[1], hsiB[2]), 0.5));
		double[] fromComplexes = H2SI.h2siToHsi(
				H2SI.interpolateH2si(H2SI.hsiToH2si(hsiA[0], hsiA[1], hsiA[2]), H2SI.hsiToH2si(hsiB[0], hsiB[1], hsiB[2]), 0.5));

		assertEquals(expectedS, fromReals[1], TOLERANCE);
		assertEquals(expectedI, fromReals[2], TOLERANCE);
		assertEquals(expectedS, fromComplexes[1], TOLERANCE);
		assertEquals(expectedI, fromComplexes[2], TOLERANCE);
	}

	/**
	 * Tests that random RGB colours survive the full trip through H2SI.
	 */
	@Test
	void testRandomRoundTripRgb() {
		for (int i = 0; i < N; i++) {
			double[] rgb = randomRgb();
			double[] hsi = H2SI.rgbToHsi(rgb[0], rgb[1], rgb[2]);

			assertArrayEquals(rgb, H2SI.hsiToRgb(hsi[0], hsi[1], hsi[2]), TOLERANCE);

			hsi = H2SI.h2siRealsToHsi(H2SI.hsiToH2siReals(hsi[0], hsi[1], hsi[2]));
			assertArrayEquals(rgb, H2SI.hsiToRgb(hsi[0], hsi[1], hsi[2]), TOLERANCE);
		}
	}

	/**
	 * Tests the corners of the RGB cube and grey. Hue runs red → blue → green, as in
	 * the paper.
	 */
	@Test
	void testKnownColours() {
		assertColour(0, 0, 0, 0, 0, 0); // black
		assertColour(1, 1, 1, 0, 0, 1); // white
		assertColour(0.5, 0.5, 0.5, 0, 0, 0.5); // grey
		assertColour(1, 0, 0, 0, 1, 0.5); // red
		assertColour(1, 0, 1, 60, 1, 0.5); // magenta
		assertColour(0, 0, 1, 120, 1, 0.5); // blue
		assertColour(0, 1, 1, 180, 1, 0.5); // cyan
		assertColour(0, 1, 0, 240, 1, 0.5); // green
		assertColour(1, 1, 0, 300, 1, 0.5); // yellow
	}

	private static void assertColour(double r, double g, double b, double hueDegrees, double S, double I) {
		assertArrayEquals(new double[] { Math.toRadians(hueDegrees), S, I }, H2SI.rgbToHsi(r, g, b), TOLERANCE);
		assertArrayEquals(new double[] { r, g, b }, H2SI.hsiToRgb(Math.toRadians(hueDegrees), S, I), TOLERANCE);
	}

	/**
	 * Tests that HSI colours too saturated for RGB are desaturated, retaining their
	 * hue and intensity.
	 */
	@Test
	void testUnreachableRgbIsDesaturated() {
		for (int i = 0; i < N; i++) {
			double H = 2 * Math.PI * ThreadLocalRandom.current().nextDouble();
			double I = ThreadLocalRandom.current().nextDouble(0.01, 0.99);

			double[] rgb = H2SI.hsiToRgb(H, 1, I);
			double[] hsi = H2SI.rgbToHsi(rgb[0], rgb[1], rgb[2]);

			assertEquals(H, hsi[0], TOLERANCE);
			assertEquals(2 * Math.min(I, 1 - I), hsi[1], TOLERANCE);
			assertEquals(I, hsi[2], TOLERANCE);
		}
	}

	/**
	 * Tests that hue is always below 2π, even when a tiny negative angle rounds up.
	 */
	@Test
	void testHueIsBelowTwoPi() {
		double half = Math.sqrt(0.5);
		assertEquals(0, H2SI.h2siRealsToHsi(new double[] { 0.5, 0.5, half, -1e-17, 0, 0 })[0]);
	}

	@Test
	void testDistance() {
		double[] black = H2SI.hsiToH2siReals(0, 0, 0);
		double[] white = H2SI.hsiToH2siReals(0, 0, 1);
		double[] grey = H2SI.hsiToH2siReals(0, 0, 0.5);
		double[] red = H2SI.hsiToH2siReals(0, 1, 0.5);

		// Lengths given by the paper
		assertEquals(Math.PI / 2, H2SI.distanceH2siReals(black, white), TOLERANCE);
		assertEquals(Math.PI / 4, H2SI.distanceH2siReals(grey, red), TOLERANCE);
		assertEquals(0, H2SI.distanceH2siReals(red, red));

		// For a small step, distance should match the paper's line element (Eq. 6, 7)
		double S = 0.6, I = 0.3, d = 1e-5;
		double[] from = H2SI.hsiToH2siReals(1, S, I);
		assertEquals(sqrt(1 / (4 * S * (2 - S))) * d, H2SI.distanceH2siReals(from, H2SI.hsiToH2siReals(1, S + d, I)), 1e-9);
		assertEquals(sqrt((2 - S) / (8 * I * (1 - I))) * d, H2SI.distanceH2siReals(from, H2SI.hsiToH2siReals(1, S, I + d)), 1e-9);
		assertEquals(sqrt(5 * S / 2) * d, H2SI.distanceH2siReals(from, H2SI.hsiToH2siReals(1 + d, S, I)), 1e-9);

		for (int i = 0; i < N; i++) {
			double[] a = randomRgb(), b = randomRgb();
			a = H2SI.rgbToHsi(a[0], a[1], a[2]);
			b = H2SI.rgbToHsi(b[0], b[1], b[2]);
			double reals = H2SI.distanceH2siReals(H2SI.hsiToH2siReals(a[0], a[1], a[2]), H2SI.hsiToH2siReals(b[0], b[1], b[2]));
			double complexes = H2SI.distanceH2si(H2SI.hsiToH2si(a[0], a[1], a[2]), H2SI.hsiToH2si(b[0], b[1], b[2]));
			assertEquals(reals, complexes, TOLERANCE);
		}
	}

	@Test
	void testInvalidInputs() {
		double[] ok = H2SI.hsiToH2siReals(0, 0, 0);
		Complex[] okC = H2SI.hsiToH2si(0, 0, 0);

		for (double bad : new double[] { -0.01, 1.01, 255, Double.NaN, Double.POSITIVE_INFINITY }) {
			assertRejected(() -> H2SI.rgbToHsi(bad, 0, 0));
			assertRejected(() -> H2SI.rgbToHsi(0, bad, 0));
			assertRejected(() -> H2SI.rgbToHsi(0, 0, bad));
			assertRejected(() -> H2SI.hsiToRgb(0, bad, 0));
			assertRejected(() -> H2SI.hsiToRgb(0, 0, bad));
			assertRejected(() -> H2SI.hsiToH2si(0, bad, 0));
			assertRejected(() -> H2SI.hsiToH2si(0, 0, bad));
			assertRejected(() -> H2SI.hsiToH2siReals(0, bad, 0));
			assertRejected(() -> H2SI.hsiToH2siReals(0, 0, bad));
			assertRejected(() -> H2SI.interpolateH2si(okC, okC, bad));
			assertRejected(() -> H2SI.interpolateH2siReals(ok, ok, bad));
		}
		assertRejected(() -> H2SI.hsiToH2siReals(Double.NaN, 0, 0));
		assertRejected(() -> H2SI.h2siToHsi(okC[0], okC[1]));
		assertRejected(() -> H2SI.h2siRealsToHsi(new double[5]));
		assertRejected(() -> H2SI.interpolateH2siReals(ok, new double[7], 0.5));
		assertRejected(() -> H2SI.interpolateH2si(okC, new Complex[2], 0.5));
		assertRejected(() -> H2SI.distanceH2siReals(new double[3], ok));
		assertRejected(() -> H2SI.distanceH2si(okC, new Complex[4]));
	}

	private static void assertRejected(Executable executable) {
		assertThrows(IllegalArgumentException.class, executable);
	}

	private static double[] randomRgb() {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return new double[] { random.nextDouble(), random.nextDouble(), random.nextDouble() };
	}

	private static double[] toReals(Complex[] c) {
		return new double[] { c[0].getReal(), c[0].getImaginary(), c[1].getReal(), c[1].getImaginary(), c[2].getReal(),
				c[2].getImaginary() };
	}

}
