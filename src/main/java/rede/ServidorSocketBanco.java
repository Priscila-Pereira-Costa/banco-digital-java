
package rede;

/**
 *
 * @author Priscila
 */


import dao.ContaDAO;
import dao.TransferenciaService;
import exception.SaldoInsuficienteException;
import model.Conta;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.Locale;

public class ServidorSocketBanco {

    public static final int PORTA = 5000;

    public static void main(String[] args) {
        iniciarServidor();
    }

    public static void iniciarServidor() {
        TransferenciaService service = new TransferenciaService();
        ContaDAO contaDAO = new ContaDAO();

        try (ServerSocket servidor = new ServerSocket(PORTA)) {
            System.out.println("Servidor Socket Bancário aguardando conexões na porta " + PORTA + "...");

            while (true) {
                Socket cliente = servidor.accept();
                new Thread(() -> atenderCliente(cliente, contaDAO, service)).start();
            }
        } catch (IOException e) {
            System.out.println("Erro no servidor socket: " + e.getMessage());
        }
    }

    private static void atenderCliente(Socket cliente, ContaDAO contaDAO, TransferenciaService service) {
        try (Socket socket = cliente;
             BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter saida = new PrintWriter(socket.getOutputStream(), true)) {

            System.out.println("Cliente conectado: " + socket.getInetAddress().getHostAddress());

            String linha;
            while ((linha = entrada.readLine()) != null) {
                if (linha.equalsIgnoreCase("SAIR")) {
                    saida.println("OK;CONEXAO_ENCERRADA");
                    break;
                }
                String resposta = processarComando(linha, contaDAO, service);
                saida.println(resposta);
            }
        } catch (IOException e) {
            System.out.println("Conexão encerrada com o cliente: " + e.getMessage());
        }
    }

    private static String processarComando(String comando, ContaDAO contaDAO, TransferenciaService service) {
        try {
            String[] partes = comando.trim().split(";");
            String operacao = partes[0].toUpperCase();

            switch (operacao) {
                case "CONSULTAR": {
                    if (partes.length < 2) return "ERRO;FORMATO_INVALIDO";
                    int numero = Integer.parseInt(partes[1].trim());
                    Conta conta = contaDAO.buscarPorNumero(numero);
                    if (conta == null) return "ERRO;CONTA_NAO_ENCONTRADA";
                    return String.format(Locale.US, "SALDO;%.2f", conta.getSaldo());
                }
                case "DEPOSITAR": {
                    if (partes.length < 3) return "ERRO;FORMATO_INVALIDO";
                    int numero = Integer.parseInt(partes[1].trim());
                    double valor = Double.parseDouble(partes[2].trim().replace(",", "."));
                    Conta atualizada = service.depositar(numero, valor);
                    return String.format(Locale.US, "OK;DEPOSITO_REALIZADO;SALDO:%.2f", atualizada.getSaldo());
                }
                case "SACAR": {
                    if (partes.length < 3) return "ERRO;FORMATO_INVALIDO";
                    int numero = Integer.parseInt(partes[1].trim());
                    double valor = Double.parseDouble(partes[2].trim().replace(",", "."));
                    Conta atualizada = service.sacar(numero, valor);
                    return String.format(Locale.US, "OK;SAQUE_REALIZADO;SALDO:%.2f", atualizada.getSaldo());
                }
                default:
                    return "ERRO;OPERACAO_DESCONHECIDA";
            }
        } catch (SaldoInsuficienteException e) {
            return "ERRO;SALDO_INSUFICIENTE";
        } catch (NumberFormatException | SQLException e) {
            return "ERRO;" + e.getMessage();
        }
    }
}
