package cl.santotomas.restaurantevolcan.connectivity;

import java.net.URI;
import java.nio.charset.StandardCharsets;

/** Validation shared by the forms and the network boundary. No Android dependencies. */
public final class InputRules {
  private InputRules() {}

  public static int quantity(String value) {
    try {
      int n = Integer.parseInt(value.trim());
      if (n < 1 || n > 999999) throw new NumberFormatException();
      return n;
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("La cantidad debe ser un entero entre 1 y 999999.");
    }
  }

  public static String required(String value, int max, String label) {
    String clean = value == null ? "" : value.trim();
    if (clean.isEmpty() || clean.length() > max)
      throw new IllegalArgumentException(label + ": completa entre 1 y " + max + " caracteres.");
    return clean;
  }

  public static String databaseUrl(String value) {
    try {
      URI u = URI.create(value.trim());
      String host = u.getHost();
      if (!"https".equals(u.getScheme())
          || host == null
          || u.getUserInfo() != null
          || u.getQuery() != null
          || u.getFragment() != null
          || u.getPort() != -1
          || !(host.endsWith(".firebaseio.com") || host.endsWith(".firebasedatabase.app"))
          || !(u.getPath().isEmpty() || "/".equals(u.getPath()))) throw new Exception();
      return "https://" + host;
    } catch (Exception e) {
      throw new IllegalArgumentException(
          "Copia la URL raíz de Realtime Database, con https:// (no la URL de la consola).");
    }
  }

  public static String broker(String value) {
    String clean = required(value, 250, "Broker");
    try {
      URI u = URI.create(clean);
      if (!("ssl".equals(u.getScheme()) || "wss".equals(u.getScheme()))
          || u.getHost() == null
          || u.getUserInfo() != null
          || u.getFragment() != null
          || u.getQuery() != null
          || u.getPort() < 1
          || u.getPort() > 65535
          || ("ssl".equals(u.getScheme()) && !u.getPath().isEmpty())) throw new Exception();
      return clean;
    } catch (Exception e) {
      throw new IllegalArgumentException(
          "Usa un broker TLS con puerto, por ejemplo ssl://test.mosquitto.org:8886.");
    }
  }

  public static String topic(String value) {
    String t = required(value, 200, "Tema");
    if (t.contains("#") || t.contains("+") || t.indexOf('\0') >= 0 || t.startsWith("$"))
      throw new IllegalArgumentException(
          "Usa un tema concreto, sin +, #, carácter nulo ni prefijo $.");
    return t;
  }

  public static String message(String value) {
    String m = required(value, 1000, "Mensaje");
    if (m.getBytes(StandardCharsets.UTF_8).length > 4096 || m.indexOf('\0') >= 0)
      throw new IllegalArgumentException(
          "El mensaje supera el tamaño permitido o contiene un carácter nulo.");
    return m;
  }
}
