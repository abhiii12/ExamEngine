package com.examengine.main;

import com.examengine.util.ConsolePrinter;
import com.examengine.util.DBConnection;
import com.examengine.util.SessionLogger;
import com.examengine.util.WelcomeScreen;

import java.util.Scanner;

/**
 * Main entry point for ExamEngine.
 *
 * Shows role selection menu:22
 * 1. Admin Panel
 * 2. Student Portal
 * 0. Exit
 *
 * Single Scanner created here and passed
 * to both menus — never create multiple
 * Scanner(System.in) objects.
 */
public class ExamEngineApp {

    public static void main(String[] args) {

        // One Scanner for entire app
        Scanner sc = new Scanner(System.in);

        WelcomeScreen.display();

        AdminMenu   adminMenu   = new AdminMenu(sc);
        StudentMenu studentMenu = new StudentMenu(sc);

        boolean running = true;

        while (running) {
            printMainMenu();

            System.out.print("  Choice: ");
            String input = sc.nextLine().trim();

            switch (input) {
                case "1" -> adminMenu.start();
                case "2" -> studentMenu.start();
                case "0" -> running = false;
                default  -> ConsolePrinter.warning(
                        "Enter 1, 2, or 0."
                );
            }
        }

        // Clean shutdown
        sc.close();
        SessionLogger.printSummary();


        DBConnection.shutdown();

        System.out.println();
        ConsolePrinter.doubleDivider(40);
        System.out.println(
                "  Thank you for using ExamEngine!"
        );
        ConsolePrinter.doubleDivider(40);
    }

    private static void printWelcome() {
        System.out.println();
        ConsolePrinter.doubleDivider(55);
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
        System.out.println(ConsolePrinter.truncate(
                "       Online Exam Simulator v1.0", 55
        ));
        System.out.println(
                "       Built with Pure Java + JDBC"
        );
        ConsolePrinter.doubleDivider(55);
    }

    private static void printMainMenu() {
        System.out.println();
        ConsolePrinter.doubleDivider(40);
        System.out.println(
                "  SELECT ROLE"
        );
        ConsolePrinter.doubleDivider(40);
        System.out.println(
                "  1.  🔐 Admin Panel"
        );
        System.out.println(
                "  2.  🎓 Student Portal"
        );
        System.out.println("  0.  Exit");
        ConsolePrinter.doubleDivider(40);
    }
}