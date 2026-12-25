[![](https://jitpack.io/v/micycle1/H2SI.svg)](https://jitpack.io/#micycle1/H2SI)

# H2SI Colour Space

A small Java library for **H2SI** (_Hilbert square, super-importance_), a perceptual colour space in which differences in hue count for more than differences in saturation or intensity, as they do in human vision.

Use it to convert, blend and compare colours. It implements the paper [H2SI – A New Perceptual Colour Space](https://www.researchgate.net/publication/261510666_H2SI_-_A_New_Perceptual_Colour_Space) by Michael Nölle, Martin Suda and Winfried Boxleitner.

## Install

Requires Java 8 or later. With Maven, via [JitPack](https://jitpack.io/#micycle1/H2SI):

```xml
<repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
</repository>
```

```xml
<dependency>
    <groupId>com.github.micycle1</groupId>
    <artifactId>H2SI</artifactId>
    <version>1.0</version>
</dependency>
```

## Example

Blend red and yellow:

```java
// RGB → HSI → H2SI
double[] red = H2SI.rgbToHsi(1, 0, 0);
double[] yellow = H2SI.rgbToHsi(1, 1, 0);
double[] a = H2SI.hsiToH2siReals(red[0], red[1], red[2]);
double[] b = H2SI.hsiToH2siReals(yellow[0], yellow[1], yellow[2]);

double[] mix = H2SI.interpolateH2siReals(a, b, 0.5);
double distance = H2SI.distanceH2siReals(a, b); // 1.19

// H2SI → HSI → RGB
double[] hsi = H2SI.h2siRealsToHsi(mix);
double[] rgb = H2SI.hsiToRgb(hsi[0], hsi[1], hsi[2]); // [0.77, 0.50, 0.23]
```

## Methods

| | Real form (`double[6]`, faster) | Complex form (`Complex[3]`) |
|---|---|---|
| From HSI | `hsiToH2siReals` | `hsiToH2si` |
| To HSI | `h2siRealsToHsi` | `h2siToHsi` |
| Blend | `interpolateH2siReals` | `interpolateH2si` |
| Compare | `distanceH2siReals` | `distanceH2si` |

`rgbToHsi` and `hsiToRgb` convert between RGB and HSI.

## Good to know

- RGB, saturation and intensity values are from 0 to 1. Hue is in radians.
- Hue runs red → blue → green, as in the paper. This is the reverse of HSL and HSV, so use this library's RGB conversions.
- Blends of vivid colours can fall outside RGB. `hsiToRgb` lowers their saturation to fit.
- Distance is the angle between two colours: black and white are π/2 apart.
