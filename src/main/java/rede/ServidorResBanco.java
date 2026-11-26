
package rede;

/**
 *
 * @author Priscila
 */
package rede;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dao.ContaDAO;
import dao.TransferenciaService;
import exception.SaldoInsuficienteException;
import model.Conta;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ServidorRestBanco {

    public static final int PORTA = 8080;
    private static final ContaDAO contaDAO = new ContaDAO();
    private static final TransferenciaService service = new TransferenciaService();

    public static void main(String[] args) throws IOException {
        iniciarServidor();
    }

    public static void iniciarServidor() throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress(PORTA), 0);
        servidor.createContext("/contas", ServidorRestBanco::tratarRequisicaoContas);
        servidor.setExecutor(null);
        servidor.start();
        System.out.println("API REST Bancária iniciada em http://localhost:" + PORTA + "/contas");
    }

    private static void tratarRequisicaoContas(HttpExchange troca) throws IOException {
        String metodo = troca.getRequestMethod().toUpperCase();
        String caminho = troca.getRequestURI().getPath();
        String[] partes = caminho.split("/");

        try {
            // Rota: /contas
            if (partes.length == 2) {
                if (metodo.equals("GET")) {
                    listarContas(troca);
                } else if (metodo.equals("POST")) {
                    cadastrarConta(troca);
                } else {
                    enviarJson(troca, 405, "{\"erro\":\"Metodo nao permitido\"}");
                }
                return;
            }

            // Rota: /contas/{numero}
            if (partes.length == 3) {
                int numero = Integer.parseInt(partes[2]);
                switch (metodo) {
                    case "GET":
                        consultarConta(troca, numero);
                        break;
                    case "PUT":
                        atualizarConta(troca, numero);
                        break;
                    case "DELETE":
                        removerConta(troca, numero);
                        break;
                    default:
                        enviarJson(troca, 405, "{\"erro\":\"Metodo nao permitido\"}");
                }
                return;
            }

            // Rotas: /contas/{numero}/depositos ou /contas/{numero}/saques
            if (partes.length == 4 && metodo.equals("POST")) {
                int numero = Integer.parseInt(partes[2]);
                String subrecurso = partes[3];
                if (subrecurso.equals("depositos")) {
                    realizarDeposito(troca, numero);
                } else if (subrecurso.equals("saques")) {
                    realizarSaque(troca, numero);
                } else {
                    enviarJson(troca, 404, "{\"erro\":\"Endpoint nao encontrado\"}");
                }
                return;
            }

            enviarJson(troca, 404, "{\"erro\":\"Endpoint nao encontrado\"}");

        } catch (NumberFormatException e) {
            enviarJson(troca, 400, "{\"erro\":\"Numero de conta ou valor invalido\"}");
        } catch (SaldoInsuficienteException e) {
            enviarJson(troca, 400, "{\"erro\":\"" + escaparJson(e.getMessage()) + "\"}");
        } catch (IllegalArgumentException e) {
            enviarJson(troca, 400, "{\"erro\":\"" + escaparJson(e.getMessage()) + "\"}");
        } catch (SQLException e) {
            enviarJson(troca, 500, "{\"erro\":\"Erro no banco de dados: " + escaparJson(e.getMessage()) + "\"}");
        }
    }

    private static void listarContas(HttpExchange troca) throws SQLException, IOException {
        List<Conta> contas = contaDAO.listar();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < contas.size(); i++) {
            sb.append(contaParaJson(contas.get(i)));
            if (i < contas.size() - 1) sb.append(",");
        }
        sb.append("]");
        enviarJson(troca, 200, sb.toString());
    }

    private static void consultarConta(HttpExchange troca, int numero) throws SQLException, IOException {
        Conta c = contaDAO.buscarPorNumero(numero);
        if (c == null) {
            enviarJson(troca, 404, "{\"erro\":\"Conta nao encontrada\"}");
            return;
        }
        enviarJson(troca, 200, contaParaJson(c));
    }

    private static void cadastrarConta(HttpExchange troca) throws SQLException, IOException {
        String corpo = lerCorpo(troca);
        String numStr = extrairCampoJson(corpo, "numero");
        String titular = extrairCampoJson(corpo, "titular");
        String saldoStr = extrairCampoJson(corpo, "saldo");

        if (numStr == null || titular == null || titular.isBlank()) {
            enviarJson(troca, 400, "{\"erro\":\"Informe numero e titular da conta\"}");
            return;
        }

        int numero = Integer.parseInt(numStr);
        double saldo = (saldoStr != null && !saldoStr.isBlank()) ? Double.parseDouble(saldoStr) : 0.0;

        if (contaDAO.buscarPorNumero(numero) != null) {
            enviarJson(troca, 400, "{\"erro\":\"Ja existe uma conta com esse numero\"}");
            return;
        }

        Conta nova = new Conta(numero, titular, saldo);
        contaDAO.inserir(nova);
        enviarJson(troca, 201, contaParaJson(nova));
    }

    private static void atualizarConta(HttpExchange troca, int numero) throws SQLException, IOException {
        String corpo = lerCorpo(troca);
        String titular = extrairCampoJson(corpo, "titular");

        if (titular == null || titular.isBlank()) {
            enviarJson(troca, 400, "{\"erro\":\"Informe o novo titular\"}");
            return;
        }

        boolean atualizado = contaDAO.atualizarTitular(numero, titular);
        if (!atualizado) {
            enviarJson(troca, 404, "{\"erro\":\"Conta nao encontrada\"}");
            return;
        }

        Conta c = contaDAO.buscarPorNumero(numero);
        enviarJson(troca, 200, contaParaJson(c));
    }

    private static void removerConta(HttpExchange troca, int numero) throws SQLException, IOException {
        boolean removido = contaDAO.remover(numero);
        if (!removido) {
            enviarJson(troca, 404, "{\"erro\":\"Conta nao encontrada\"}");
            return;
        }
        enviarJson(troca, 200, "{\"mensagem\":\"Conta " + numero + " removida com sucesso\"}");
    }

    private static void realizarDeposito(HttpExchange troca, int numero)
            throws SQLException, IOException {
        String corpo = lerCorpo(troca);
        String valorStr = extrairCampoJson(corpo, "valor");
        if (valorStr == null) {
            enviarJson(troca, 400, "{\"erro\":\"Informe o valor do deposito\"}");
            return;
        }
        double valor = Double.parseDouble(valorStr);
        Conta atualizada = service.depositar(numero, valor);
        enviarJson(troca, 200, contaParaJson(atualizada));
    }

    private static void realizarSaque(HttpExchange troca, int numero)
            throws SQLException, SaldoInsuficienteException, IOException {
        String corpo = lerCorpo(troca);
        String valorStr = extrairCampoJson(corpo, "valor");
        if (valorStr == null) {
            enviarJson(troca, 400, "{\"erro\":\"Informe o valor do saque\"}");
            return;
        }
        double valor = Double.parseDouble(valorStr);
        Conta atualizada = service.sacar(numero, valor);
        enviarJson(troca, 200, contaParaJson(atualizada));
    }

    private static String contaParaJson(Conta c) {
        return String.format(Locale.US,
                "{\"numero\":%d,\"titular\":\"%s\",\"saldo\":%.2f}",
                c.getNumero(), escaparJson(c.getTitular()), c.getSaldo());
    }

    private static String lerCorpo(HttpExchange troca) throws IOException {
        try (InputStream is = troca.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String extrairCampoJson(String json, String campo) {
        Pattern pString = Pattern.compile("\"" + campo + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher mString = pString.matcher(json);
        if (mString.find()) return mString.group(1);

        Pattern pNum = Pattern.compile("\"" + campo + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
        Matcher mNum = pNum.matcher(json);
        if (mNum.find()) return mNum.group(1);

        return null;
    }

    private static void enviarJson(HttpExchange troca, int status, String json) throws IOException {
        troca.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        troca.sendResponseHeaders(status, bytes.length);
        troca.getResponseBody().write(bytes);
        troca.close();
    }

    private static String escaparJson(String texto) {
        return texto == null ? "" : texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
