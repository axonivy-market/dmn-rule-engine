# DMN Rule Engine

*[English version](README.md)*

Halten Sie die Geschäftsregeln Ihrer Prozesse in [DMN](https://www.omg.org/dmn/)-Entscheidungstabellen, als `.dmn`-Dateien Ihres Axon Ivy Projekts. Die DMN-Engine von Apache KIE wertet sie innerhalb der Axon Ivy Engine aus. Sie müssen also nichts weiter installieren oder betreiben.

- **Business Rule element:** ein Prozesselement, das eine Entscheidung mit Ihren Prozessdaten auswertet und das Ergebnis zurückschreibt.
- **Java-API:** `RuleEngine.evaluate` wertet eine Entscheidung aus Ihrem eigenen Code aus.
- **Klare Fehler:** Jeder Fehler ist ein BPMN-Fehler, dessen Code mit `rule:engine` beginnt. Ein Error Boundary Event fängt also alle ab.

## Demo

Die Seiten der Demo gibt es auf Deutsch, Englisch, Französisch, Spanisch und Japanisch.

### Rechnungsrabatt

Starten Sie **Rule Engine Demo: invoice discount**. Die Seite zeigt eine Rechnung mit sechs Positionen, deren Rabatte die Tabelle von `dmn/invoice-discount.dmn` bestimmt. Ändern Sie die Rechnung und klicken Sie auf **Regeln anwenden** (*Apply rules*): Die Seite zeigt die Rabatte, die Summe und die Regel, die entschieden hat.

Probieren Sie Folgendes aus:

1. **Kundenstufe:** Ändern Sie Silber in Gold. Der Rabatt steigt von 2 % auf 5 %, und der Sonderrabatt wechselt von 0,5 % für die 4 Kategorien zu 1 % für die 3 Zubehörpositionen.
2. **Kategorien:** Ändern Sie die Kategorie einer Position. Mit weniger Zubehörpositionen oder weniger Kategorien bestimmt eine andere Regel den Sonderrabatt.
3. **Bestellbetrag:** Ändern Sie die Anzahl Laptops von 4 auf 5. Der Bestellbetrag steigt von 9.200 auf 10.400, und ein Silber-Kunde erhält 4 % statt 2 %.
4. **Die Tabelle:** Ändern Sie `dmn/invoice-discount.dmn` im Designer und klicken Sie erneut auf **Regeln anwenden**. Die nächste Auswertung verwendet die geänderte Datei.

So ist die Demo aufgebaut:

- Der aufrufbare Unterprozess `InvoicePricing`, `price(Invoice)`, summiert die Positionen zum Bestellbetrag, führt ein Business Rule element aus, bei dem **Inputs from** und **Results to** beide auf `in.invoice` stehen, und wendet die Rabatte an. Schlagen die Regeln fehl, gibt er den Fehler in `errorCode` und `errorMessage` zurück.
- Die Tabelle `invoice_discount` hat 16 Regeln und die Hit Policy FIRST: Die erste Regel, die zutrifft, entscheidet. Zwei ihrer Spalten berechnen ihren Wert in FEEL aus den Positionen der Rechnung: `count(invoice.lines[category = "Accessories"])` und `count(distinct values(invoice.lines.category))`.

### Ein Fehler der Regeln

Starten Sie **Rule Engine Demo: an error of the rules** und klicken Sie auf **Weiter** (*Next*). Die Gold-Rechnung trifft auf zwei Regeln von `dmn/invoice-discount-unique.dmn` zu, einer Kopie der Tabelle mit der Hit Policy UNIQUE. Die Regeln können also nicht entscheiden. Das Business Rule element wirft `rule:engine:dmn:evaluation_failed`, sein Error Boundary Event fängt den Fehler ab, und eine Aufgabe bittet eine Person, die Rechnung zu genehmigen oder abzulehnen. Ändern Sie die Kundenstufe, bevor Sie auf **Weiter** klicken, entscheiden die Regeln, und es entsteht keine Aufgabe.

Das Error Boundary Event fängt nur `rule:engine:dmn:evaluation_failed` ab. Andere Fehler, zum Beispiel eine fehlende DMN-Datei, sind Fehler des Prozesses und werden dort nicht behandelt.

## Setup

### Installieren

Installieren Sie das Produkt aus dem Market. Es fügt Ihrem Projekt den Konnektor `dmn-rule-engine` als Abhängigkeit hinzu und kann das Demo-Projekt `dmn-rule-engine-demo` importieren. Der Konnektor hat keine Variablen.

### DMN-Regel erstellen

Die VS-Code-Erweiterung **Axon Ivy DMN-Regeln** (`axonivy.dmn-rule-engine`) erstellt eine Entscheidungstabelle aus den Datenklassen Ihres Projekts. Sie arbeitet neben der Erweiterung Axon Ivy Designer.

1. Wählen Sie **Axon Ivy > New > New DMN Rule** im Menü einer Datei Ihres Projekts oder **Axon Ivy: New DMN Rule** in der Befehlspalette. In einem deutschen VS Code heisst der Befehl **Neue DMN-Regel erstellen**.
2. Wählen Sie das Projekt und geben Sie einen Namen ein, zum Beispiel `member-discount`. Die Regel ist die Datei `dmn/member-discount.dmn`.
3. Wählen Sie eine Datenklasse als Eingabe und eine als Ausgabe und klicken Sie auf **Entscheidungstabelle erstellen** (*Create decision table*). Oder klicken Sie auf **Überspringen, Standardtabelle behalten** (*Skip*): Die Standardtabelle hat eine Texteingabe und eine Textausgabe.
4. Die Datei öffnet sich. Fügen Sie Ihre Regeln über der Platzhalterregel ein, die immer zutrifft.
5. Verwenden Sie die Entscheidung in einem Prozess, wie unten beschrieben: **Inputs from** ist ein Objekt der Eingabe-Datenklasse, zum Beispiel `in.invoice`, und **Results to** ist ein Objekt der Ausgabe-Datenklasse.

Die Eingabe-Datenklasse wird zu einer Eingabe mit einer Spalte pro Wert, auch für die Datenklassen, die sie enthält, zum Beispiel `invoice.customer.tier`. Die Ausgabe-Datenklasse wird zum Ergebnis mit einer Spalte pro Feld.

- **Datum und Zeit:** Verwenden Sie in diesen Datenklassen die Typen von `java.time`. Die Erweiterung übernimmt auch die Axon Ivy Typen `Date`, `Time` und `DateTime` sowie `java.util.Date` in die Tabelle, das Business Rule element lehnt sie aber ab, siehe [Unterstützte Typen](#unterstützte-typen).
- **Ausgabe:** Jede Ausgabespalte schreibt ihr Feld, auch mit einem leeren Wert. Wählen Sie eine Ausgabe-Datenklasse, die nur die Felder enthält, über die die Regeln entscheiden, nicht die Datenklasse der Eingabe.
- **Ausgelassen:** Felder, die die Tabelle nicht verwenden kann, werden ausgelassen und auf der Seite markiert: andere Typen wie Enums, Namen, die Schlüsselwörter der Ausdruckssprache FEEL sind, wie `function`, und Felder, die zu einer Datenklasse zurückführen, die sie enthält.

### DMN-Datei hinzufügen

Legen Sie Ihr Modell direkt in den Ordner `dmn` Ihres Projekts, als `dmn/<model>.dmn`. Der Name der Datei ist der Name des Modells. Bearbeiten Sie sie mit einem DMN-Editor, zum Beispiel dem DMN-Editor von Apache KIE.

- Die DMN-Dateien der Projekte, die Ihr Projekt benötigt, zählen auch, auch die gepackter Projekte (`.iar`).
- Haben zwei Dateien denselben Namen, gewinnt die Ihres eigenen Projekts gegen die eines benötigten Projekts. Zwischen zwei benötigten Projekten gewinnt das erste in der Reihenfolge von Axon Ivy.

### Eine Entscheidung in einem Prozess verwenden

1. Fügen Sie ein **Program**-Element hinzu und wählen Sie die Java-Klasse `com.axonivy.utils.dmn.rule.engine.BusinessRuleElement`.
2. Legen Sie in seiner Maske fest:
   - **Decision:** Jede Entscheidung der DMN-Dateien steht in der Liste als `model › decision`. Eine Datei, die die DMN-Engine nicht lesen kann, ist mit ⚠️ markiert, und das Element nennt den Grund, wenn es läuft.
   - **Inputs from:** das Objekt, aus dem die Eingaben kommen: eine Axon Ivy Datenklasse wie `in.invoice` oder ein Wert für eine Entscheidung mit nur einer Eingabe. Objekte einfacher Java-Klassen werden nicht unterstützt.
   - **Results to:** das Objekt, in das das Ergebnis geht: eine Axon Ivy Datenklasse oder ein Feld für ein Ergebnis, das ein einzelner Wert ist.

Felder werden über ihren Namen zugeordnet:

- **Eingaben:** Jede Eingabe der Entscheidung liest das Feld mit ihrem Namen, zum Beispiel liest die Eingabe `orderAmount` das Feld `in.invoice.orderAmount`. Eine Entscheidung mit nur einer Eingabe darf das Objekt selbst lesen, zum Beispiel `in.customer.age`.
- **Ergebnisse:** Das Ergebnis füllt das Feld mit dem Namen der Entscheidung. Sonst füllt eine Struktur die Felder mit den Namen ihrer Komponenten. Sonst wird das Ergebnis in das Objekt selbst geschrieben.
- Felder werden über ihre Getter gelesen. Eine leere Zahl bleibt also leer (`null`).

### Fehler

Fangen Sie die Fehler mit einem Error Boundary Event ab. Der Code `rule:engine` fängt alle ab, und die Meldung des Fehlers nennt die Ursache.

| Fehlercode | Ausgelöst, wenn |
| --- | --- |
| `rule:engine:mapping` | keine Entscheidung gewählt ist, das Objekt der Eingaben oder der Ergebnisse fehlt, ein Feld fehlt, oder ein Wert nicht zu seinem Typ passt. |
| `rule:engine:dmn:model_not_found` | das Projekt keine DMN-Datei mit dem Namen des Modells hat. |
| `rule:engine:dmn:invalid_model` | die DMN-Engine das Modell nicht lesen kann. |
| `rule:engine:dmn:decision_not_found` | das Modell diese Entscheidung nicht hat. Die Meldung nennt seine Entscheidungen. |
| `rule:engine:dmn:evaluation_failed` | die Entscheidung fehlschlägt, zum Beispiel weil zwei Regeln einer UNIQUE-Tabelle zutreffen. |
| `rule:engine:dmn` | die DMN-Engine aus einem anderen Grund fehlschlägt. |

### Eine Entscheidung in Java auswerten

```java
EvaluateResponse response = RuleEngine.evaluate("discount", "discount",
    Map.of("purchaseAmount", 1200, "type", "Gold", "country", "DE"));
response.result();     // 15
response.messages();   // Warnungen der Engine, zum Beispiel dass keine Regel zutraf
```

- Das Modell ist eine DMN-Datei des Projekts, wie beim Business Rule element. Ausgewertet werden nur die angefragte Entscheidung und die Entscheidungen, die sie braucht.
- Ein Fehler ist eine `RuleEngineException`, deren `code()` `MODEL_NOT_FOUND`, `INVALID_MODEL`, `DECISION_NOT_FOUND` oder `EVALUATION_FAILED` ist.

### Unterstützte Typen

| DMN | Prozessdaten |
| --- | --- |
| string | String |
| boolean | Boolean, boolean |
| number | Number, Integer, Long, Short, Byte, Double, Float, BigDecimal, BigInteger und ihre primitiven Typen |
| date | `java.time.LocalDate` |
| time | `java.time.LocalTime` |
| date and time | `java.time.LocalDateTime` |
| Struktur (ein Typ mit Komponenten) | Eine Datenklasse: Jede Komponente ist das Feld mit ihrem Namen |
| Liste (ein Typ, der eine Sammlung ist) | Eine Liste von Axon Ivy oder eine `java.util.List` eines dieser Typen. Eine Eingabe darf auch ein Array sein. |

- Ein im Modell definierter Typ zählt als der Grundtyp, auf dem er aufbaut, zum Beispiel `tAmount` auf number.
- Datums- und Zeitwerte gehen als ISO-Text an die Engine: `2026-01-15`, `10:30:00`, `2026-01-15T10:30:00`. Der Typ muss passen: Ein Datum passt nicht zu einem Datum mit Uhrzeit.
- Eine Datenklasse sendet nur die Komponenten, die das Modell deklariert; ihre anderen Felder werden nicht gesendet. Eine Struktur in einem Ergebnis wird zu einem neuen Objekt der Datenklasse des Felds, auch verschachtelt und in Listen.
- Andere Typen werden abgelehnt. Im Modell zum Beispiel Dauern und `Any`, auch wenn der Wert oder die Liste leer ist. In den Prozessdaten zum Beispiel Enums, die Axon Ivy Typen `Date`, `Time` und `DateTime` sowie `java.util.Date`.

### Bekannte Einschränkungen

- Ein Aufruf der DMN-Engine hat noch kein Zeitlimit, und fehlgeschlagene Aufrufe werden nicht protokolliert.
- Ergebnisse werden noch nicht streng geprüft: Eine Dezimalzahl für ein Feld mit ganzen Zahlen wird abgeschnitten (aus 3,7 wird 3), und eine Zahl für ein Datumsfeld wird ein Datum.
- Die Axon Ivy Typen `Date`, `Time` und `DateTime` sowie `java.util.Date` werden noch nicht unterstützt.
- Die Regeln ändern sich mit dem Projekt: Auf einer Axon Ivy Engine deployen Sie das Projekt erneut, um eine Regel zu ändern. Im Designer verwendet die nächste Auswertung die gespeicherte Datei.
- Jede Auswertung liest und kompiliert das Modell erneut, und das Business Rule element kompiliert es zweimal.
- Nur die Dateien direkt im Ordner `dmn` werden gefunden, nicht die in seinen Unterordnern.
- Für die Eingaben und Ergebnisse werden nur Axon Ivy Datenklassen unterstützt, keine Objekte einfacher Java-Klassen.
- Ein Modell, das eine andere DMN-Datei importiert, wird mit `rule:engine:dmn:invalid_model` abgelehnt.
