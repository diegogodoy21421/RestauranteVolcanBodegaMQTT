package cl.santotomas.restaurantevolcan.connectivity;

import static org.junit.Assert.*;

import org.junit.Test;

public class InputRulesTest {
  @Test
  public void validatesPositiveIntegerAndBoundaries() {
    assertEquals(1, InputRules.quantity(" 1 "));
    assertEquals(999999, InputRules.quantity("999999"));
    for (String bad : new String[] {"0", "-1", "1.5", "1000000", "9999999999999999", "", "one"})
      assertThrows(IllegalArgumentException.class, () -> InputRules.quantity(bad));
  }

  @Test
  public void acceptsOnlyRootFirebaseHttpsUrls() {
    assertEquals(
        "https://demo-default-rtdb.firebaseio.com",
        InputRules.databaseUrl("https://demo-default-rtdb.firebaseio.com/"));
    assertEquals(
        "https://demo.europe-west1.firebasedatabase.app",
        InputRules.databaseUrl("https://demo.europe-west1.firebasedatabase.app"));
    for (String bad :
        new String[] {
          "http://demo.firebaseio.com",
          "https://console.firebase.google.com/project/demo",
          "https://demo.firebaseio.com/volcan",
          "https://demo.firebaseio.com.evil.test",
          "https://user@demo.firebaseio.com",
          "https://demo.firebaseio.com?x=y"
        }) assertThrows(IllegalArgumentException.class, () -> InputRules.databaseUrl(bad));
  }

  @Test
  public void mqttRequiresTlsPortAndExactTopic() {
    assertEquals(
        "ssl://test.mosquitto.org:8886", InputRules.broker("ssl://test.mosquitto.org:8886"));
    assertEquals(
        "wss://test.mosquitto.org:8081/mqtt",
        InputRules.broker("wss://test.mosquitto.org:8081/mqtt"));
    for (String bad :
        new String[] {
          "tcp://host:1883",
          "ssl://host",
          "ssl://host:99999",
          "ssl://user:pass@host:8886",
          "ssl://host:8886/path"
        }) assertThrows(IllegalArgumentException.class, () -> InputRules.broker(bad));
    assertEquals("volcan/demo", InputRules.topic("volcan/demo"));
    for (String bad : new String[] {"", "volcan/#", "volcan/+", "$SYS/test", "test\0x"})
      assertThrows(IllegalArgumentException.class, () -> InputRules.topic(bad));
  }

  @Test
  public void trimsMessagesAndRejectsEmptyOrOversizedInput() {
    assertEquals("Reposición confirmada", InputRules.message(" Reposición confirmada "));
    for (String bad : new String[] {"  ", "a".repeat(1001), "a\0b"})
      assertThrows(IllegalArgumentException.class, () -> InputRules.message(bad));
  }
}
