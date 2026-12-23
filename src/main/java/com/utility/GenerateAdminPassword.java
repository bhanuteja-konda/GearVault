package com.utility;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import org.mindrot.jbcrypt.BCrypt;

public class GenerateAdminPassword {

	public static void main(String[] args) {
		try (Scanner scanner = new Scanner(System.in)) {
			System.out.print("Enter the password you want for campus_admin: ");
			String password = scanner.nextLine();

			if (password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72) {
				System.out.println("Choose a non-blank password of up to 72 UTF-8 bytes.");
				return;
			}

			String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));
			System.out.println("Copy this hash into MySQL:");
			System.out.println(hash);
		}
	}
}