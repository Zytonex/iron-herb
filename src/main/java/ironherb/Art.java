package ironherb;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

import javax.swing.ImageIcon;

final class Art {
    private static final int[] COLORS = {
        0x80dfb1, 0xf58182, 0xf4cb73, 0xb2cd78, 0x83c8ef, 0xd690cf, 0x99bd79, 0x85def3, 0xd4a486,
        0x95be7e, 0xc9d87c, 0x86c676, 0xc78f82, 0xbf9ae8
    };
    final BufferedImage image = new BufferedImage(18, 20, BufferedImage.TYPE_INT_ARGB);
    private final Graphics2D g = image.createGraphics();

    Art(int i) {
        if (i >= 0) sprig(0, 0, 2, COLORS[i]);
        else icon(-i - 1, 0, 1);
        g.dispose();
    }

    static ImageIcon get(int i) {
        return new ImageIcon(new Art(i).image);
    }

    private void pix(String[] art, int x, int y, double scale, int... col) {
        AffineTransform a = g.getTransform();
        g.translate(x, y);
        g.scale(scale, scale);
        for (int j = 0; j < art.length; j++)
            for (int i = 0; i < art[j].length(); i++) {
                int n = art[j].charAt(i) - '0';
                if (n > 0) {
                    g.setColor(new Color(col[n - 1]));
                    g.fillRect(i, j, 1, 1);
                }
            }
        g.setTransform(a);
    }

    private void sprig(int x, int y, double s, int co) {
        pix(
                new String[] {
                    "       33",
                    "      323",
                    "     3223",
                    " 11  322 ",
                    " 132 21  ",
                    "  1321 33",
                    "    21322",
                    "   21221 ",
                    "  21     ",
                    " 1       "
                },
                x,
                y,
                s,
                0x518a63,
                0x8cb964,
                co);
    }

    private void icon(int type, int x, int y) {
        switch (type) {
            case 0:
                pix(
                        new String[] {
                            "    2 22 ",
                            "  2 122  ",
                            "   212   ",
                            "  33133  ",
                            " 343333  ",
                            " 33433 3 ",
                            "3 3  3  3",
                            " 3  3    ",
                            "3   3    "
                        },
                        x,
                        y,
                        2,
                        0x549968,
                        0x95c96b,
                        0xc98154,
                        0xffcc8a);
                break;
            case 1:
                pix(
                        new String[] {
                            "   11  1 ",
                            " 1111 11 ",
                            "  11121  ",
                            "   2 322 ",
                            "  323433 ",
                            " 343234  ",
                            "  3 3433 ",
                            "     32  "
                        },
                        x,
                        y,
                        2,
                        0x7db56d,
                        0x9ca4bc,
                        0xe2e2ee,
                        0xffffff);
                break;
            case 2:
                pix(
                        new String[] {
                            "       2 ",
                            "    2 2  ",
                            " 2 2 21  ",
                            " 12 21   ",
                            " 12 11  2",
                            "  211 22 ",
                            " 131211  ",
                            "   311   ",
                            "  13     "
                        },
                        x,
                        y,
                        2,
                        0x62a96c,
                        0xb8d969,
                        0xdec77d);
                break;
            case 3:
                pix(
                        new String[] {
                            "  33  3  ",
                            " 343 332 ",
                            " 232 343 ",
                            "  33 232 ",
                            " 343 33  ",
                            " 232343  ",
                            "   2232  ",
                            "    2    "
                        },
                        x,
                        y,
                        2,
                        0x682e40,
                        0x9c4154,
                        0xe0616b,
                        0xffae94);
                break;
            case 4:
                pix(
                        new String[] {
                            "      2  ",
                            " 2  2  3 ",
                            "  3 1 2  ",
                            "   1 1  2",
                            " 3  3 3  ",
                            "  2 2  1 ",
                            "  1  21  ",
                            "   212   "
                        },
                        x,
                        y,
                        2,
                        0x876449,
                        0xe0b179,
                        0xf0d491);
                break;
        }
    }
}
