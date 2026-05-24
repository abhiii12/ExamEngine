package com.examengine.util;

import com.examengine.dao.ResultDAO;

/**
 * Displays welcome screen when app starts.
 * Shows ASCII art + live system stats + tips.
 *
 * Same concept as EduTrack's WelcomeScreen.
 * First impression = product feel.
 */
public class WelcomeScreen {

    public static void display() {

        System.out.println();
        ConsolePrinter.doubleDivider(58);

        // ASCII art
        System.out.println(
                "  ███████╗██╗  ██╗ █████╗ ███╗   ███╗"
        );
        System.out.println(
                "  ██╔════╝╚██╗██╔╝██╔══██╗████╗ ████║"
        );
        System.out.println(
                "  █████╗   ╚███╔╝ ███████║██╔████╔██║"
        );
        System.out.println(
                "  ██╔══╝   ██╔██╗ ██╔══██║██║╚██╔╝██║"
        );
        System.out.println(
                "  ███████╗██╔╝ ██╗██║  ██║██║ ╚═╝ ██║"
        );
        System.out.println(
                "  ╚══════╝╚═╝  ╚═╝╚═╝  ╚═╝╚═╝     ╚═╝"
        );
        System.out.println();
        System.out.println(
                "        Online Exam Simulator v1.0"
        );
        System.out.println(
                "        Built with Pure Java + JDBC"
        );

        ConsolePrinter.doubleDivider(58);
        System.out.println();
        System.out.println(
                "  Loading system data..."
        );

        try { Thread.sleep(600); }
        catch (InterruptedException ignored) {}

        // Live stats from DB
        new ResultDAO().printSystemStats();

        // Usage tips
        System.out.println();
        ConsolePrinter.divider(58);
        System.out.println("  💡 QUICK START");
        ConsolePrinter.divider(58);
        System.out.println(
                "  Admin  → Add questions (3) " +
                        "→ Create exam (6)"
        );
        System.out.println(
                "  Student → Register (1) " +
                        "→ Login (2) → Take exam (2)"
        );
        System.out.println(
                "  Tip: Questions must exist " +
                        "before creating an exam"
        );
        ConsolePrinter.divider(58);

        System.out.println();
        System.out.print(
                "  Press ENTER to continue..."
        );
        try {
            System.in.read();
            System.in.skip(
                    System.in.available()
            );
        } catch (Exception ignored) {}
    }
}