package com.lld.inmemoryfilesystemv2;

import com.lld.inmemoryfilesystemv2.shell.Shell;

public class Main {
    public static void main(String[] args) {
        FileSystem fs = new FileSystem();
        Shell shell = new Shell(fs);

        System.out.println("=== InMemory File System ===\n");

        // Create directory structure
        shell.execute("mkdir home");
        shell.execute("mkdir home/user");
        shell.execute("mkdir home/user/documents");
        shell.execute("mkdir home/user/projects");

        // Navigate
        shell.execute("cd home/user");
        System.out.print("pwd > "); shell.execute("pwd");

        // Create files
        shell.execute("touch readme.txt");
        shell.execute("touch notes.txt");

        // Write content
        shell.execute("echo \"Hello World! This is my file system.\" > readme.txt");
        shell.execute("echo \"Some notes here\" > notes.txt");

        // List (simple)
        System.out.print("ls > "); shell.execute("ls");

        // List (detailed)
        System.out.println("ls -l >");
        shell.execute("ls -l");

        // Read file content
        System.out.print("cat readme.txt > "); shell.execute("cat readme.txt");
        System.out.print("cat notes.txt > "); shell.execute("cat notes.txt");

        // Navigate with ..
        shell.execute("cd ..");
        System.out.print("pwd after cd .. > "); shell.execute("pwd");

        // Navigate with absolute path
        shell.execute("cd /home/user/documents");
        System.out.print("pwd after cd /home/user/documents > "); shell.execute("pwd");

        // Error cases
        System.out.println("\n=== Error Cases ===");
        shell.execute("cd nonexistent");          // path not found
        shell.execute("mkdir home");               // already exists (from root)
        shell.execute("cat documents");            // is a directory
        shell.execute("echo \"text\" > missing");  // file not found

        System.out.println("\n=== Done ===");
    }
}
