package bibliotecaLeMais.api.http;

import bibliotecaLeMais.api.json.ApiJson;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class ApiRequest {
    private ApiRequest() {
    }

    public static Map<String, String> lerParametros(HttpExchange exchange) throws IOException {
        Map<String, String> parametros = new HashMap<>();
        adicionarFormulario(parametros, exchange.getRequestURI().getRawQuery());

        String corpo = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (corpo.trim().isEmpty()) {
            return parametros;
        }

        String tipo = exchange.getRequestHeaders().getFirst("Content-Type");
        if (tipo != null && tipo.toLowerCase(Locale.ROOT).contains("application/json")) {
            parametros.putAll(ApiJson.lerObjeto(corpo));
        } else {
            adicionarFormulario(parametros, corpo);
        }
        return parametros;
    }

    private static void adicionarFormulario(Map<String, String> parametros, String formulario) {
        if (formulario == null || formulario.isEmpty()) {
            return;
        }
        for (String campo : formulario.split("&")) {
            int separador = campo.indexOf('=');
            String chave = separador < 0 ? campo : campo.substring(0, separador);
            String valor = separador < 0 ? "" : campo.substring(separador + 1);
            parametros.put(decodificar(chave), decodificar(valor));
        }
    }

    private static String decodificar(String valor) {
        return URLDecoder.decode(valor, StandardCharsets.UTF_8);
    }
}