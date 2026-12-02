package bibliotecaLeMais.api.json;

import bibliotecaLeMais.model.Emprestimo;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Reserva;
import bibliotecaLeMais.model.Usuario;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ApiJson {
    private static final Pattern CAMPO = Pattern.compile(
            "\"([A-Za-z0-9_]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|(-?\\d+|true|false|null))");

    private ApiJson() {
    }

    public static Map<String, String> lerObjeto(String json) {
        Map<String, String> campos = new HashMap<>();
        Matcher matcher = CAMPO.matcher(json);
        while (matcher.find()) {
            String valor = matcher.group(2) == null ? matcher.group(3) : decodificar(matcher.group(2));
            campos.put(matcher.group(1), "null".equals(valor) ? "" : valor);
        }
        return campos;
    }

    public static String livro(Livro livro) {
        return "{\"id\":" + livro.getId() + ",\"titulo\":" + texto(livro.getTitulo())
                + ",\"autor\":" + texto(livro.getAutor()) + "}";
    }

    public static String exemplar(Exemplar exemplar) {
        return "{\"id\":" + exemplar.getId() + ",\"codigo\":" + texto(String.valueOf(exemplar.getId()))
                + ",\"status\":" + texto(exemplar.getStatus().name())
                + ",\"livro\":" + livro(exemplar.getLivro()) + "}";
    }

    public static String usuario(Usuario usuario) {
        return "{\"id\":" + usuario.getId() + ",\"nome\":" + texto(usuario.getNome())
                + ",\"email\":" + texto(usuario.getEmail()) + ",\"perfil\":"
                + texto(usuario.getPerfil().name()) + ",\"telefone\":"
                + texto(usuario.getTelefone() == null ? "" : usuario.getTelefone()) + "}";
    }

    public static String emprestimo(Emprestimo emprestimo) {
        String devolucao = emprestimo.getDataDevolucao() == null
                ? "null" : texto(emprestimo.getDataDevolucao().toString());
        return "{\"id\":" + emprestimo.getId() + ",\"exemplar\":" + exemplar(emprestimo.getExemplar())
                + ",\"usuario\":" + usuario(emprestimo.getUsuario()) + ",\"dataLimiteDevolver\":"
                + texto(emprestimo.getDataLimiteDevolver().toString()) + ",\"dataDevolucao\":" + devolucao
                + ",\"multa\":" + emprestimo.getMulta() + ",\"renovacoes\":"
                + emprestimo.getRenovacoes() + "}";
    }

    public static String reserva(Reserva reserva) {
        return "{\"id\":" + reserva.getIdReserva() + ",\"exemplar\":" + exemplar(reserva.getExemplar())
                + ",\"usuario\":" + usuario(reserva.getUsuario())
                + ",\"ativa\":" + reserva.isAtiva() + "}";
    }

    public static <T> String lista(List<T> itens, Function<T, String> converter) {
        StringJoiner json = new StringJoiner(",", "[", "]");
        itens.forEach(item -> json.add(converter.apply(item)));
        return json.toString();
    }

    public static String erro(String mensagem) {
        return "{\"erro\":" + texto(mensagem == null ? "Erro na solicitação." : mensagem) + "}";
    }

    public static String texto(String valor) {
        StringBuilder json = new StringBuilder("\"");
        for (char caractere : valor.toCharArray()) {
            switch (caractere) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (caractere < 0x20) {
                        json.append(String.format("\\u%04x", (int) caractere));
                    } else {
                        json.append(caractere);
                    }
                }
            }
        }
        return json.append('"').toString();
    }

    private static String decodificar(String valor) {
        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < valor.length(); i++) {
            char caractere = valor.charAt(i);
            if (caractere != '\\') {
                resultado.append(caractere);
                continue;
            }
            if (++i == valor.length()) {
                throw new IllegalArgumentException("Conteúdo JSON inválido.");
            }
            switch (valor.charAt(i)) {
                case '"', '\\', '/' -> resultado.append(valor.charAt(i));
                case 'b' -> resultado.append('\b');
                case 'f' -> resultado.append('\f');
                case 'n' -> resultado.append('\n');
                case 'r' -> resultado.append('\r');
                case 't' -> resultado.append('\t');
                case 'u' -> {
                    if (i + 4 >= valor.length()) {
                        throw new IllegalArgumentException("Conteúdo JSON inválido.");
                    }
                    try {
                        resultado.append((char) Integer.parseInt(valor.substring(i + 1, i + 5), 16));
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Conteúdo JSON inválido.", e);
                    }
                    i += 4;
                }
                default -> throw new IllegalArgumentException("Conteúdo JSON inválido.");
            }
        }
        return resultado.toString();
    }
}