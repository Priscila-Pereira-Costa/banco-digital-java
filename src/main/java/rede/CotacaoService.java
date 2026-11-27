
package rede;

/**
 *
 * @author Priscila
 */


import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CotacaoService {

    private static final String URL_COTACAO = "https://economia.awesomeapi.com.br/json/last/USD-BRL,EUR-BRL";

    public static String consultarCotacoes() throws IOException, InterruptedException {
        HttpClient cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        HttpRequest requisicao = HttpRequest.newBuilder()
                .uri(URI.create(URL_COTACAO))
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> resposta = cliente.send(
                requisicao,
                HttpResponse.BodyHandlers.ofString()
        );

        if (resposta.statusCode() != 200) {
            throw new IOException("Erro HTTP ao consultar cotação: código " + resposta.statusCode());
        }

        String json = resposta.body();

        String usdCompra = extrairValor(json, "USDBRL", "bid");
        String usdVenda = extrairValor(json, "USDBRL", "ask");
        String eurCompra = extrairValor(json, "EURBRL", "bid");
        String eurVenda = extrairValor(json, "EURBRL", "ask");

        return String.format(
                "Cotação Atual (AwesomeAPI - Status 200 OK)%n%n" +
                "Dólar Comercial (USD -> BRL):%n" +
                "  Compra: R$ %s | Venda: R$ %s%n%n" +
                "Euro (EUR -> BRL):%n" +
                "  Compra: R$ %s | Venda: R$ %s",
                usdCompra, usdVenda, eurCompra, eurVenda
        );
    }

    private static String extrairValor(String json, String bloco, String campo) {
        Pattern p = Pattern.compile("\"" + bloco + "\".*?\"" + campo + "\":\"([^\"]+)\"");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1).replace(".", ",");
        }
        return "N/D";
    }

    public static void main(String[] args) {
        try {
            System.out.println(consultarCotacoes());
        } catch (IOException | InterruptedException e) {
            System.out.println("Falha ao consultar API externa: " + e.getMessage());
        }
    }
}
