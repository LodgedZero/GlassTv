package com.glasstv.home;

/** Turns a flat shape into thick, clear glass that bends the picture behind it. Works on plain numbers only. */
final class Lens {
    /** The clock's fonts: Modern, Rounded, Stencil and Serif. The first three are centre lines, the last is outlines (Lora, SIL Open Font License). */
    static final float LINE = 16.5f, SPACE = 6.5f;
    static final int ROUNDED = 1, SERIF = 3;
    static final float[][] WIDE = {
        {47f, 29.75f, 47f, 47f, 50f, 47f, 47f, 43f, 47f, 47f, 17f},
        {47f, 28.8f, 46.8f, 47f, 50f, 47f, 47f, 43.3f, 47f, 47f, 17f},
        {47f, 29.75f, 47f, 47f, 50f, 47f, 47f, 44.8f, 47f, 47f, 17f},
        {76.7f, 50.4f, 62.3f, 67.7f, 70.1f, 64.8f, 67.9f, 60.5f, 66.2f, 67.9f, 17f}};
    static final String[][] SHAPES = {
        {
            "M7.5 24C7.5 14 13 7.5 23.5 7.5C34 7.5 39.5 14 39.5 24L39.5 76C39.5 86 34 92.5 23.5 92.5C13 92.5 7.5 86 7.5 76Z",
            "M21.5 0L21.5 100M3 21L18.5 6.4",
            "M7.5 33L7.5 24C7.5 14 13 7.5 23.5 7.5C34 7.5 39.5 14 39.5 24L39.5 30C39.5 50 9 62 8 92.5M-.2 92.5L46 92.5",
            "M7.5 31L7.5 24C7.5 14 13 7.5 23.5 7.5C34 7.5 39.5 14 39.5 24L39.5 33C39.5 43 34 48.5 25 48.5L17 48.5M25 48.5C34 48.5 39.5 54 39.5 64L39.5 76C39.5 86 34 92.5 23.5 92.5C13 92.5 7.5 86 7.5 76L7.5 69",
            "M25.5 0C25.5 20 14 48 7.5 72.5L50 72.5M35 0L35 100",
            "M43 7.5L9.5 7.5L9.5 50M10 46C13 40.5 17.5 38 24 38C34 38 39.5 44.5 39.5 55L39.5 76C39.5 86 34 92.5 23.5 92.5C13 92.5 7.5 86 7.5 76L7.5 71.5",
            "M39.5 30L39.5 24C39.5 14 34 7.5 23.5 7.5C13 7.5 7.5 14 7.5 24L7.5 76C7.5 86 13 92.5 23.5 92.5C34 92.5 39.5 86 39.5 76L39.5 59C39.5 48 34 42.5 24.5 42.5C15 42.5 7.5 48 7.5 58",
            "M0 7.5L36 7.5C35 36 18 58 17 100",
            "M23.5 7.5C13 7.5 8.5 13 8.5 22L8.5 33C8.5 43 14 48 23.5 48C33 48 38.5 43 38.5 33L38.5 22C38.5 13 34 7.5 23.5 7.5ZM23.5 48C13 48 7.5 54 7.5 64L7.5 77C7.5 87 13 92.5 23.5 92.5C34 92.5 39.5 87 39.5 77L39.5 64C39.5 54 34 48 23.5 48Z",
            "M7.5 70L7.5 76C7.5 86 13 92.5 23.5 92.5C34 92.5 39.5 86 39.5 76L39.5 24C39.5 14 34 7.5 23.5 7.5C13 7.5 7.5 14 7.5 24L7.5 41C7.5 52 13 57.5 22.5 57.5C32 57.5 39.5 52 39.5 42",
            "M8.5 33L8.5 33.1M8.5 67L8.5 67.1"},
        {
            "M7.5 24C7.5 14 13 7.5 23.5 7.5C34 7.5 39.5 14 39.5 24L39.5 76C39.5 86 34 92.5 23.5 92.5C13 92.5 7.5 86 7.5 76Z",
            "M20.5 8.3L20.5 91.7M7.5 21L20.5 8.3",
            "M7.8 28L7.8 24C7.8 14 13.5 8.3 23.5 8.3C33.5 8.3 39.2 14 39.2 24L39.2 29C39.2 48 13 62 9.5 91.7L38.5 91.7",
            "M7.8 26L7.8 24C7.8 14 13.5 8.3 23.5 8.3C33.5 8.3 39.2 14 39.2 24L39.2 33C39.2 43 34 48.5 25 48.5L20 48.5M25 48.5C34 48.5 39.2 54 39.2 64L39.2 76C39.2 86 33.5 91.7 23.5 91.7C13.5 91.7 7.8 86 7.8 76L7.8 74",
            "M25 8.3C21 30 14 52 8.3 71.5L41.5 71.5M31.5 50L31.5 91.7",
            "M37 8.3L11 8.3L9.5 45C13 41 17.5 39 23.5 39C33.5 39 39.2 45 39.2 56L39.2 76C39.2 86 33.5 91.7 23.5 91.7C13.5 91.7 7.8 86 7.8 76L7.8 74",
            "M39.2 26L39.2 24C39.2 14 33.5 8.3 23.5 8.3C13.5 8.3 7.8 14 7.8 24L7.8 76C7.8 86 13.5 91.7 23.5 91.7C33.5 91.7 39.2 86 39.2 76L39.2 59C39.2 48 34 42.5 24 42.5C15 42.5 7.8 48 7.8 58",
            "M8.3 8.3L35 8.3C33 36 18 60 15.5 91.7",
            "M23.5 7.5C13 7.5 8.5 13 8.5 22L8.5 33C8.5 43 14 48 23.5 48C33 48 38.5 43 38.5 33L38.5 22C38.5 13 34 7.5 23.5 7.5ZM23.5 48C13 48 7.5 54 7.5 64L7.5 77C7.5 87 13 92.5 23.5 92.5C34 92.5 39.5 87 39.5 77L39.5 64C39.5 54 34 48 23.5 48Z",
            "M7.8 74L7.8 76C7.8 86 13.5 91.7 23.5 91.7C33.5 91.7 39.2 86 39.2 76L39.2 24C39.2 14 33.5 8.3 23.5 8.3C13.5 8.3 7.8 14 7.8 24L7.8 41C7.8 52 13 57.5 23 57.5C32 57.5 39.2 52 39.2 42",
            "M8.5 33L8.5 33.1M8.5 67L8.5 67.1"},
        {
            "M20 7.8C12 9 7.5 15 7.5 24L7.5 76C7.5 85 12 91 20 92.2M27 7.8C35 9 39.5 15 39.5 24L39.5 76C39.5 85 35 91 27 92.2",
            "M21.5 0L21.5 100M-1 21.5L9.5 12",
            "M7.5 33L7.5 24C7.5 14 13 7.5 23.5 7.5C34 7.5 39.5 14 39.5 24L39.5 30C39.5 36 37.8 41 34.6 46M29.5 53C20 65 9 74 8 92.5M-.2 92.5L46 92.5",
            "M7.5 31L7.5 24C7.5 14 13 7.5 23.5 7.5C34 7.5 39.5 14 39.5 24L39.5 33C39.5 42 36 47.5 29 48.5M29 48.5C36 49.5 39.5 55 39.5 64L39.5 76C39.5 86 34 92.5 23.5 92.5C13 92.5 7.5 86 7.5 76L7.5 69M10 48.5L22.5 48.5",
            "M17.5 0C17.5 20 11 48 7.5 72.5L21.5 72.5M35 0L35 100M35 72.5L50 72.5",
            "M43 7.5L9.5 7.5L9.5 48M23.6 38.2C34 38.2 39.5 44.5 39.5 55L39.5 76C39.5 86 34 92.5 23.5 92.5C13 92.5 7.5 86 7.5 76L7.5 71.5",
            "M39.5 30L39.5 24C39.5 14 34 7.5 23.5 7.5C13 7.5 7.5 14 7.5 24L7.5 76C7.5 85 12 91 20 92.2M27 92.2C35 91 39.5 85 39.5 76L39.5 59C39.5 48 34 42.5 21.7 42.5",
            "M0 7.5L22 7.5M36.5 0C35.5 34 18 58 17 100",
            "M20 7.8C12.5 9 8.5 14 8.5 22L8.5 33C8.5 41 12 47 19 48M19 48C11.5 49 7.5 55 7.5 64L7.5 77C7.5 86 12 91 20 92.2M27 7.8C34.5 9 38.5 14 38.5 22L38.5 33C38.5 41 35 47 28 48M28 48C35.5 49 39.5 55 39.5 64L39.5 77C39.5 86 35 91 27 92.2",
            "M7.5 70L7.5 76C7.5 86 13 92.5 23.5 92.5C34 92.5 39.5 86 39.5 76L39.5 24C39.5 15 35 9 27 7.8M20 7.8C12 9 7.5 15 7.5 24L7.5 41C7.5 52 13 57.5 25.3 57.5",
            "M8.5 33L8.5 33.1M8.5 67L8.5 67.1"},
        {
            "M38.4 102.2Q27.8 102.2 20.4 97.7Q13 93.2 8.5 85.7Q4.1 78.2 2 69.3Q0 60.3 0 51.5Q0 42.7 2.4 33.7Q4.9 24.6 9.8 17Q14.7 9.4 21.9 4.7Q29.2 0 39 0Q49.2 0 56.4 4.6Q63.5 9.2 68 16.7Q72.5 24.2 74.6 33.1Q76.7 42 76.7 50.8Q76.7 59.5 74.4 68.6Q72.1 77.7 67.3 85.3Q62.6 92.9 55.4 97.6Q48.2 102.2 38.4 102.2ZM39.2 92.3Q44.1 92.3 47.3 89.2Q50.6 86.2 52.3 80.8Q54.1 75.4 54.7 68.4Q55.4 61.5 55.4 53.8Q55.4 45.3 54.8 37.4Q54.2 29.5 52.4 23.3Q50.7 17 47.4 13.4Q44.1 9.8 38.7 9.8Q33.7 9.8 30.3 12.8Q27 15.9 24.9 21.4Q22.9 26.8 22.1 33.8Q21.2 40.8 21.2 48.6Q21.2 54.5 21.6 60.6Q21.9 66.8 23 72.4Q24 78.1 26 82.5Q27.9 87 31.2 89.7Q34.5 92.3 39.2 92.3Z",
            "M10.3 100L10.3 90.8Q13.5 90.6 15.7 89.9Q17.9 89.2 19.1 86.7Q20.3 84.2 20.3 78.6L20.3 22.6L5 31.7L0 23.3L32 0L40.4 0L40.4 77.1Q40.4 80.9 40.3 84.4Q40.2 87.8 39.9 89.7Q42.2 89.4 45.6 89.3Q49 89.2 50.4 89.2L50.4 100Z",
            "M0 100Q0 92.7 1.9 87Q3.8 81.3 6.9 76.7Q10.1 72.1 13.9 68.2Q17.7 64.2 21.8 60.5Q32 51 36.2 43.3Q40.5 35.6 40.5 28.1Q40.5 23.6 39.4 19.4Q38.3 15.2 35.3 12.5Q32.4 9.8 27.1 9.9Q23.3 9.9 20.3 11.7Q17.3 13.4 15.8 15.8Q17.3 17.3 17.9 19.4Q18.6 21.5 18.6 23Q18.6 24.6 17.6 26.7Q16.6 28.9 14.6 30.4Q12.6 32 9.1 32Q4.7 31.7 2.4 28.8Q0.1 25.8 0.1 21.8Q0.1 18.6 2.1 14.9Q4.1 11.2 8 7.8Q11.9 4.3 17.5 2.2Q23.2 0 30.6 0Q36.2 0 41.7 1.4Q47.2 2.8 51.8 5.9Q56.4 8.9 59.1 14Q61.9 19 61.9 26.4Q61.9 29.9 60.6 33.7Q59.4 37.6 56 42.1Q52.7 46.6 46.6 52.5Q40.6 58.4 31.1 66.2Q23.5 72.5 19.8 77.7Q16.2 82.8 15.5 85.6L42.9 86.3Q46.1 86.5 48.4 85.8Q50.7 85.2 52 83.2Q53.4 81.1 53.4 77.2L62.3 77.2L61.2 100Z",
            "M30.3 102.2Q19.8 102.2 13.1 99.1Q6.4 95.9 3.2 91.2Q0 86.5 0 81.7Q0 77.5 2.6 74.4Q5.2 71.2 9.5 71.1Q13 70.9 14.9 72.5Q16.9 74 17.7 76.1Q18.6 78.2 18.6 80Q18.6 81.4 18 83.2Q17.5 84.9 16.3 86.5Q17.9 89.1 21.4 90.6Q25 92 28.9 92Q37.7 92 42.2 86.7Q46.6 81.4 46.6 73.6Q46.6 68.9 44.8 64.1Q43 59.4 38.5 56.2Q34.1 53.1 26 53.2Q25 53.2 22.5 53.4Q20 53.5 18.7 53.6L18.7 43.6Q19.8 43.7 20.8 43.7Q21.8 43.7 22.8 43.7Q28.9 43.7 33.2 41.5Q37.6 39.2 39.9 35.3Q42.2 31.4 42.3 26.3Q42.5 21.4 41.1 17.7Q39.8 14 36.9 11.9Q34.1 9.8 29.3 9.8Q25.6 9.8 22.5 11.6Q19.4 13.4 18.3 15.6Q19.6 17.2 20 19.2Q20.5 21.2 20.5 22.5Q20.5 24.2 19.6 26.3Q18.7 28.5 16.6 30Q14.5 31.6 11 31.4Q6.7 31.3 4.5 28.4Q2.2 25.4 2.2 21.4Q2.2 17.2 5.4 12.2Q8.7 7.1 15.2 3.6Q21.8 0 31.6 0Q40.2 0 47.3 2.4Q54.3 4.7 58.4 10.2Q62.6 15.6 62.6 24.7Q62.6 28.4 60.5 32.9Q58.5 37.4 53.9 41.2Q49.3 45 41.6 46.8Q55 49.2 61.4 56.4Q67.7 63.7 67.7 72.6Q67.7 82.1 62.9 88.8Q58.1 95.4 49.7 98.8Q41.2 102.2 30.3 102.2Z",
            "M56.4 77.1Q56.4 80.9 56.3 84.4Q56.1 87.8 55.9 89.7Q58.2 89.4 61.6 89.3Q64.9 89.2 66.3 89.2L66.3 100L26.5 100L26.5 90.8L27.4 90.8Q30.6 90.8 32.9 90.1Q35.2 89.4 36.5 86.8Q37.8 84.2 37.8 78.6L37.8 74.7L0 74.7L0 61.6L47.9 0L56.4 0L56.4 62.2L70.1 62.2L70.1 74.7L56.4 74.7ZM37.7 29.3L13 61.7L37.8 61.9L38 29.3Z",
            "M28.8 102.2Q19.7 102.2 13.3 99.3Q6.8 96.4 3.4 92Q0 87.6 0 83.1Q0 79.1 2.5 75.8Q5 72.6 9.4 72.5Q12.8 72.3 14.8 73.8Q16.8 75.3 17.6 77.4Q18.4 79.5 18.4 81.4Q18.4 82.5 18.1 84.1Q17.7 85.8 16.9 87.2Q17.6 88.7 19.4 89.9Q21.2 91.1 23.5 91.7Q25.8 92.3 27.8 92.3Q33.4 92.3 36.8 89.4Q40.2 86.5 41.8 81.8Q43.3 77.2 43.3 72.5Q43.3 69.3 42.9 65.2Q42.5 61.2 40.9 57.3Q39.2 53.4 35.8 50.8Q32.4 48.3 26.5 48.3Q24.6 48.3 21.9 48.8Q19.3 49.3 16.1 50.4Q13 51.5 9.8 53.5L3.8 48.9L3.2 2.2L39.4 2.2Q44.3 2.2 47.1 0.6Q50 -1 50 -6.8L58.8 -6.8L57.8 15.8L14 16.6L14 41.5Q17.2 40.1 21.9 39.1Q26.7 38.1 30.9 38.1Q39.5 38.1 45.9 40.6Q52.4 43.2 56.6 47.6Q60.8 52 62.8 57.6Q64.8 63.3 64.8 69.6Q64.8 80.3 59.6 87.6Q54.3 95 46.1 98.6Q37.8 102.2 28.8 102.2Z",
            "M33.7 102.2Q21.2 102.2 13.8 96.4Q6.4 90.6 3.2 80Q0 69.4 0 55Q0 50.1 1 43.2Q2 36.2 4.3 28.7Q6.7 21.2 11 14.7Q15.4 8.1 22.1 4.1Q28.8 0 38.3 0Q47.1 0 52.7 2.9Q58.4 5.9 61 10.1Q63.7 14.4 63.7 18.7Q63.7 22.5 61.5 25.6Q59.2 28.6 54.9 28.6Q49.7 28.6 47.7 25.6Q45.7 22.6 45.7 19.8Q45.7 18.7 46.1 16.9Q46.5 15.1 47.6 13.7Q46.5 12 44.1 10.8Q41.6 9.5 38.1 9.8Q34.1 10.1 31.1 12.4Q28.1 14.7 26 18.4Q24 22.1 22.8 26.7Q21.6 31.3 21 36.2Q20.4 41.1 20.3 45.5Q21.8 43.7 24.7 42Q27.5 40.2 31.1 39Q34.8 37.8 38.1 37.7Q45.9 37.4 51.5 39.7Q57.1 42 60.8 46.4Q64.4 50.8 66.1 56.8Q67.9 62.8 67.9 70Q67.9 78.8 63.5 86.1Q59.1 93.4 51.3 97.8Q43.6 102.2 33.7 102.2ZM34.4 92.5Q39.2 92.5 42 89.7Q44.7 87 45.7 82.6Q46.8 78.2 46.8 73.5Q46.8 70.3 46.4 66.1Q46.1 62 44.8 58Q43.6 54.1 41.1 51.5Q38.5 48.9 34.2 48.9Q31.3 48.9 28.6 50.1Q25.8 51.4 23.7 53.5Q21.5 55.6 20.3 58.1Q20.3 63 20.9 68.9Q21.6 74.7 23.3 80.1Q24.9 85.5 27.6 89Q30.3 92.5 34.4 92.5Z",
            "M25.8 102.2Q21.5 102.2 19.8 99.7Q18 97.2 18 94.1Q18 91.3 19.3 87Q20.7 82.7 22.8 77.4Q24.9 72.2 27.1 67Q29.5 61.5 32.5 54.2Q35.6 46.9 39.7 37.6Q43.7 28.2 48.7 16.3L19.4 16.1Q14.7 15.9 11.7 18.1Q8.8 20.3 8.8 26L0 26L1 2.2L60.5 2.2L60.5 14.9Q55.7 24.6 52.3 33.7Q48.9 42.7 46.2 51.8Q43.4 60.9 41 70.7Q38.5 80.4 35.8 91.6Q34.8 95.5 32.3 99Q29.9 102.4 25.8 102.2Z",
            "M31.7 102.2Q26.7 102.2 21.2 101Q15.6 99.7 10.8 96.9Q6 94.1 3 89.5Q0 84.8 0 77.9Q0 72.6 2.7 67.7Q5.4 62.8 9.6 58.7Q13.8 54.6 18.4 52Q9.2 46.2 5.4 39.2Q1.5 32.3 1.5 26.7Q1.5 19.8 4.4 14.8Q7.3 9.8 12 6.5Q16.8 3.2 22.3 1.6Q27.8 0 33.2 0Q40.5 0 47.1 2.7Q53.6 5.4 57.8 10.8Q62 16.1 62 23.7Q62 28.5 59.5 32.8Q57 37.2 53.1 40.6Q49.3 44.1 45.4 46.6Q52.5 51 57.1 55.7Q61.7 60.5 64 65.6Q66.2 70.7 66.2 76Q66.2 85.1 61.4 90.9Q56.6 96.6 48.7 99.4Q40.8 102.2 31.7 102.2ZM31.8 92.5Q38.5 92.6 42.4 88.6Q46.2 84.6 46.2 78.9Q46.2 73.6 42.3 67.9Q38.4 62.3 28.1 57.1Q22.5 61.5 19.9 67Q17.3 72.5 17 76.5Q16.8 83.1 20.9 87.7Q25.1 92.3 31.8 92.5ZM36.3 40.9Q40.8 37.6 43.8 32.9Q46.8 28.2 46.9 24.3Q47.2 17.3 43.4 13.5Q39.7 9.8 34.4 9.8Q30.3 9.8 27.3 11.5Q24.3 13.3 22.7 16.2Q21.1 19.1 21.1 22.8Q21.1 28.2 25.6 33.3Q30.2 38.4 36.3 40.9Z",
            "M29.6 102.2Q20.4 102.2 14.8 99.6Q9.2 96.9 6.6 92.7Q4.1 88.5 4.1 83.9Q4.1 80.2 6.5 76.9Q8.9 73.6 13.3 73.6Q18.6 73.6 20.4 76.6Q22.2 79.6 22.2 82.4Q22.2 83.5 21.7 85.4Q21.2 87.3 20.3 88.4Q21.4 90.1 23.8 91.3Q26.3 92.5 29.7 92.3Q33.8 92 36.9 90Q39.9 88 42.1 84.5Q44.3 81 45.6 76.5Q46.9 72.1 47.4 67Q47.9 61.9 47.6 56.6Q45.4 59.2 40.4 61.7Q35.3 64.2 30 64.5Q22.3 64.7 16.7 62.4Q11 60.1 7.3 55.6Q3.6 51.1 1.8 45.1Q0 39.1 0 32Q0 22.6 4.3 15.4Q8.5 8.2 16.1 4.1Q23.7 0 33.7 0Q43 0 49.5 3.5Q56 7 60.1 13.3Q64.1 19.7 66 28.4Q67.9 37 67.9 47.2Q67.9 53.5 67 60.9Q66.1 68.3 63.8 75.6Q61.5 82.8 57.2 88.9Q52.9 95 46.2 98.6Q39.4 102.2 29.6 102.2ZM33.9 53.4Q36.9 53.4 39.5 52.1Q42.2 50.8 44.3 48.7Q46.4 46.6 47.6 44.1Q47.6 37.4 46.9 31.3Q46.2 25.1 44.6 20.3Q43 15.4 40.3 12.6Q37.6 9.8 33.5 9.8Q29.3 9.8 26.5 12.5Q23.7 15.2 22.4 19.6Q21.1 23.9 21.1 28.8Q21.1 31.8 21.5 36Q21.9 40.2 23.2 44.2Q24.4 48.2 27 50.8Q29.6 53.4 33.9 53.4Z",
            "M8.5 33L8.5 33.1M8.5 67L8.5 67.1"}}; // digits 0 to 9, then two round dots; 100 high. M move, L line, Q and C curves, Z close

    /** The part of a digit that keeps its shape when the digits are made taller: waists, bars and flags. */
    private static final float[][] STILL = {{50, 50}, {22, 32}, {50, 50}, {38, 59}, {62, 78}, {34, 54}, {38, 60}, {50, 50}, {38, 59}, {40, 62}, {50, 50}};

    static int glyph(char c) { return c == ':' ? 10 : c - '0'; }

    static float width(int font, String s, float space) {
        float w = -space;
        for (int i = 0; i < s.length(); i++) w += WIDE[font][glyph(s.charAt(i))] + space;
        return w;
    }

    /** Where a point goes when the digit is made extra taller. The ends and the still part only move, the rest stretches. */
    static float stretch(int glyph, float y, float extra) {
        if (extra == 0) return y;
        if (glyph == 10) return y + extra * y / 100;
        float a = STILL[glyph][0], b = STILL[glyph][1], first = Math.max(0, a - 22), second = Math.max(0, 78 - b);
        float done = Math.max(0, Math.min(first, y - 22)) + Math.max(0, Math.min(second, y - b));
        return y + extra * done / (first + second);
    }

    /** How the glass looks. Everything runs from 0 to 1. */
    static final class Look {
        float milk = .20f, bend = .6f, edge = .3f, shine = .7f, frost = .15f, rainbow = .1f, shadow = .1f, round = .12f, crisp = .5f;
        int tint = -1; // 0xRRGGBB, or -1 to take the colour from the picture
    }

    /**
     * A flat, clear slab with a thin polished edge. The middle shows the picture as it is, slightly lifted;
     * only the edge bends it, and only a hair of light runs along the rim.
     *
     * @param back  the picture behind the glass, 0xRRGGBB
     * @param shape how much of each pixel the glass covers, 0 to 255
     * @param front how much of each pixel is hidden by something standing in front, 0 to 255, or null
     * @param unit  pixels for 100 steps of the digit drawings
     * @return the glass and its shadow, 0xAARRGGBB
     */
    static int[] render(int[] back, byte[] shape, byte[] front, int w, int h, float unit, Look k) {
        int n = w * h;
        float[] cover = new float[n];
        for (int i = 0; i < n; i++) cover[i] = (shape[i] & 255) / 255f;
        int corner = Math.round(unit * .05f * k.round);
        if (corner > 0) { // blurring and cutting again at half rounds every corner and leaves straight edges where they are
            soften(cover, w, h, corner);
            soften(cover, w, h, corner);
            for (int i = 0; i < n; i++) cover[i] = Math.max(0, Math.min(1, (cover[i] - .5f) * corner * 1.7f + .5f));
        }
        float band = Math.max(3, unit * (.012f + .075f * k.edge)), hair = Math.max(1.1f, unit * .0048f) * (1 + .5f * k.crisp), reach = unit * .42f * k.bend;
        float[] in = inside(cover, w, h, band * 1.5f), lean = in.clone();
        soften(lean, w, h, Math.max(1, Math.round(unit * .004f)));
        soften(lean, w, h, Math.max(1, Math.round(unit * .004f)));
        int[] soft = k.frost > .01f ? blur(back, w, h, Math.max(1, Math.round(unit * .06f * k.frost))) : back;
        float[] near = cover.clone(), far = null;
        soften(near, w, h, Math.max(1, Math.round(unit * .005f)));
        if (k.shadow > .01f) {
            far = cover.clone();
            soften(far, w, h, Math.max(1, Math.round(unit * .035f)));
            soften(far, w, h, Math.max(1, Math.round(unit * .035f)));
        }
        long red = 0, green = 0, blue = 0, count = 1;
        for (int i = 0; i < n; i += 7) if (cover[i] > 0) {
            red += soft[i] >> 16 & 255;
            green += soft[i] >> 8 & 255;
            blue += soft[i] & 255;
            count++;
        }
        float ar = red / (float) count, ag = green / (float) count, ab = blue / (float) count, most = Math.max(60, Math.max(ar, Math.max(ag, ab)));
        // On a bright sky white glass would vanish, so there it darkens instead.
        float bright = ar * .3f + ag * .59f + ab * .11f > 168 ? 1 : 0;
        float tr = 255 * mix(.80f + .20f * ar / most, .42f * ar / most - .14f, bright), tg = 255 * mix(.85f + .15f * ag / most, .48f * ag / most - .06f, bright), tb = 255 * mix(.90f + .10f * ab / most, .58f * ab / most + .06f, bright);
        if (k.tint >= 0) {
            tr = k.tint >> 16 & 255;
            tg = k.tint >> 8 & 255;
            tb = k.tint & 255;
        }
        int drop = Math.round(unit * .02f);
        float milk = Math.min(1, k.milk * (1 + .55f * bright)), rest = 1 - k.milk; // solid colour has no glass left in it
        int[] out = new int[n];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int i = y * w + x;
            float full = cover[i], show = front == null ? 1 : 1 - (front[i] & 255) / 255f;
            if (show <= 0) continue;
            float dark = near[i] * .42f * Math.min(1, k.shine) * rest;
            if (far != null && y >= drop) dark = Math.max(dark, far[i - drop * w] * .65f * k.shadow);
            if (full <= 0) {
                if (dark > .004f) out[i] = (int) (255 * dark * show) << 24;
                continue;
            }
            float gx = lean[y * w + Math.min(w - 1, x + 1)] - lean[y * w + Math.max(0, x - 1)], gy = lean[Math.min(h - 1, y + 1) * w + x] - lean[Math.max(0, y - 1) * w + x];
            float len = (float) Math.sqrt(gx * gx + gy * gy);
            if (len > .0001f) {
                gx /= len;
                gy /= len;
            }
            float steep = Math.min(1, len), d = in[i], rim = Math.max(0, 1 - d / band) * steep;
            // A round edge on a flat slab: nothing bends until close to the rim, then the light swings far inwards.
            float push = reach * (1 - (float) Math.sqrt(Math.max(0, 1 - rim * rim))), fan = .16f * k.rainbow;
            float r = pick(soft, w, h, x + gx * push * (1 - fan), y + gy * push * (1 - fan), 16);
            float g = pick(soft, w, h, x + gx * push, y + gy * push, 8);
            float b = pick(soft, w, h, x + gx * push * (1 + fan), y + gy * push * (1 + fan), 0);
            // Wide, slow bands of light lie across the glass, as if from a window.
            float wave = (x * .8f + y) / unit, sheen = .5f + .5f * (float) Math.sin(wave * 2.9f + 1.1f * (float) Math.sin(wave * 1.3f + .6f));
            float veil = Math.min(1, milk * (1 + (bright > 0 ? -.45f : .55f) * (sheen - .5f) * 2 * rest * k.shine));
            r = mix(r, tr, veil);
            g = mix(g, tg, veil);
            b = mix(b, tb, veil);
            float lit = gx * .62f + gy * .785f, turn = Math.abs(lit); // 1 on edges facing the light from the upper left, -1 straight opposite
            // The edge is a touch lighter than the slab, and the side away from the light a touch darker.
            float tone = rim * rim * rest * k.shine;
            float lift = tone * (lit > 0 ? .12f + .16f * lit : .16f), fall = tone * (1 - turn) * .20f;
            float line = d < hair ? 1 : Math.max(0, 1 - (d - hair) / (hair * .9f));
            float under = d < hair * 1.5f ? 0 : Math.max(0, 1 - (d - hair * 1.5f) / (hair * 2.2f));
            float spark = line * steep * k.shine * rest * (.20f + (lit > 0 ? 1.05f : .75f) * (float) Math.pow(turn, 2)) * (1 + .35f * k.crisp);
            float shine = Math.min(1, lift + spark);
            float deep = (1 - fall) * (1 - (.20f + .22f * bright) * under * turn * steep * k.shine * rest);
            r = mix(r * deep, 255, shine);
            g = mix(g * deep, 255, shine);
            b = mix(b * deep, 255, shine);
            float a = full + (1 - full) * dark, part = full / a;
            out[i] = (int) (255 * a * show) << 24 | clamp(r * part) << 16 | clamp(g * part) << 8 | clamp(b * part);
        }
        return out;
    }

    /** One colour of the picture between four pixels. */
    private static float pick(int[] p, int w, int h, float x, float y, int shift) {
        x = Math.max(0, Math.min(w - 1.001f, x));
        y = Math.max(0, Math.min(h - 1.001f, y));
        int ix = (int) x, iy = (int) y, i = iy * w + ix;
        float fx = x - ix, fy = y - iy;
        return mix(mix(p[i] >> shift & 255, p[i + 1] >> shift & 255, fx), mix(p[i + w] >> shift & 255, p[i + w + 1] >> shift & 255, fx), fy);
    }

    private static float mix(float a, float b, float k) { return a + (b - a) * k; }

    private static int clamp(float v) { return v <= 0 ? 0 : v >= 255 ? 255 : (int) v; }

    /** True distance from each covered pixel to the edge of the shape. Every pixel passes on the way to its nearest edge. */
    private static float[] inside(float[] cover, int w, int h, float most) {
        int n = w * h;
        short[] ox = new short[n], oy = new short[n];
        final short none = 9999;
        for (int i = 0; i < n; i++) if (cover[i] >= .5f) ox[i] = oy[i] = none;
        for (int y = 1; y < h; y++) {
            for (int x = 1; x < w - 1; x++) {
                int i = y * w + x;
                if (cover[i] < .5f) continue;
                pass(ox, oy, i, i - 1, -1, 0);
                pass(ox, oy, i, i - w, 0, -1);
                pass(ox, oy, i, i - w - 1, -1, -1);
                pass(ox, oy, i, i - w + 1, 1, -1);
            }
            for (int x = w - 2; x > 0; x--) if (cover[y * w + x] >= .5f) pass(ox, oy, y * w + x, y * w + x + 1, 1, 0);
        }
        for (int y = h - 2; y >= 0; y--) {
            for (int x = w - 2; x > 0; x--) {
                int i = y * w + x;
                if (cover[i] < .5f) continue;
                pass(ox, oy, i, i + 1, 1, 0);
                pass(ox, oy, i, i + w, 0, 1);
                pass(ox, oy, i, i + w + 1, 1, 1);
                pass(ox, oy, i, i + w - 1, -1, 1);
            }
            for (int x = 1; x < w - 1; x++) if (cover[y * w + x] >= .5f) pass(ox, oy, y * w + x, y * w + x - 1, -1, 0);
        }
        float[] d = new float[n];
        for (int i = 0; i < n; i++) {
            if (cover[i] < .5f) {
                d[i] = 0;
                continue;
            }
            if (ox[i] == none) {
                d[i] = most;
                continue;
            }
            int edge = i + oy[i] * w + ox[i];
            d[i] = Math.min(most, Math.max(0, (float) Math.sqrt(ox[i] * ox[i] + oy[i] * oy[i]) - .5f + cover[Math.max(0, Math.min(n - 1, edge))]));
        }
        return d;
    }

    private static void pass(short[] ox, short[] oy, int i, int from, int dx, int dy) {
        if (ox[from] == 9999) return;
        int x = ox[from] + dx, y = oy[from] + dy;
        if (ox[i] == 9999 || x * x + y * y < ox[i] * ox[i] + oy[i] * oy[i]) {
            ox[i] = (short) x;
            oy[i] = (short) y;
        }
    }

    private static void soften(float[] p, int w, int h, int r) {
        float[] line = new float[Math.max(w, h)];
        for (int y = 0; y < h; y++) run(p, y * w, 1, w, r, line);
        for (int x = 0; x < w; x++) run(p, x, w, h, r, line);
    }

    private static void run(float[] p, int start, int step, int n, int r, float[] line) {
        for (int i = 0; i < n; i++) line[i] = p[start + i * step];
        float sum = line[0] * (r + 1), all = 2 * r + 1;
        for (int i = 0; i < r; i++) sum += line[Math.min(n - 1, i)];
        for (int i = 0; i < n; i++) {
            sum += line[Math.min(n - 1, i + r)] - (i == 0 ? line[0] : line[Math.max(0, i - r - 1)]);
            p[start + i * step] = sum / all;
        }
    }

    private static int[] blur(int[] p, int w, int h, int r) {
        int n = w * h;
        int[] out = new int[n];
        float[] c = new float[n];
        for (int shift = 0; shift <= 16; shift += 8) {
            for (int i = 0; i < n; i++) c[i] = p[i] >> shift & 255;
            soften(c, w, h, r);
            soften(c, w, h, r);
            for (int i = 0; i < n; i++) out[i] |= (int) c[i] << shift;
        }
        return out;
    }
}
