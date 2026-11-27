
package rede;

/**
 *
 * @author Priscila
 */


import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClienteSocketBanco {

    public static String enviarComando(String host, int porta, String comando) throws IOException {
        try (Socket socket = new Socket(host, porta);
             PrintWriter saida = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            saida.println(comando);
            return entrada.readLine();
        }
    }

    public static void main(String[] args) {
        String endereco = "localhost";
        int porta = ServidorSocketBanco.PORTA;

        try (Socket socket = new Socket(endereco, porta);
             BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));
             PrintWriter saida = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            while (true) {
                System.out.println("\n=== BANCO JAVA (TCP SOCKET) ===");
                System.out.println("1 - Consultar saldo");
                System.out.println("2 - Depositar");
                System.out.println("3 - Sacar");
                System.out.println("0 - Sair");
                System.out.print("Escolha uma opção: ");

                String opcao = teclado.readLine();
                if (opcao == null || opcao.equals("0")) {
                    saida.println("SAIR");
                    System.out.println("Resposta: " + entrada.readLine());
                    break;
                }

                System.out.print("Número da conta: ");
                String conta = teclado.readLine();
                String requisicao;

                switch (opcao) {
                    case "1" -> requisicao = "CONSULTAR;" + conta;
                    case "2" ->                         {
                            System.out.print("Valor do depósito: ");
                            String valor = teclado.readLine();
                            requisicao = "DEPOSITAR;" + conta + ";" + valor;
                        }
                    case "3" ->                         {
                            System.out.print("Valor do saque: ");
                            String valor = teclado.readLine();
                            requisicao = "SACAR;" + conta + ";" + valor;
                        }
                    default -> {
                        System.out.println("Opção inválida.");
                        continue;
                    }
                }

                saida.println(requisicao);
                String resposta = entrada.readLine();
                System.out.println("Resposta do servidor: " + resposta);
            }

        } catch (IOException e) {
            System.out.println("Erro de conexão com o servidor: " + e.getMessage());
        }
    }
}