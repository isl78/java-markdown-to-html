import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;


public class Main {
    public static void main(String[] args) {
        for (int i = 1; i <= 10; i++) {
            String path = String.format("./tests/test_%02d/input.md", i);
            ArrayList<String> fileResult = fileRead(path);
            if (fileResult == null) {
                continue;
            }
            ArrayList<String> html = convert(fileResult);
            fileWrite(html, i);
        }
    }

    public static ArrayList<String> fileRead(String path) {
        ArrayList<String> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line = reader.readLine();
            while (line != null) {
                result.add(line);
                line = reader.readLine();
            }
        } catch (IOException e) {
            System.out.println("Не открылся: -> " + e.getMessage());
            return null;
        }
        return result;
    }

    public static void fileWrite(ArrayList<String> fileWr, int fileNumber) {
        String fileName = String.format("./tests/test_%02d/output.html", fileNumber);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            for (int i = 0; i < fileWr.size(); i++) {
                writer.write(fileWr.get(i));
                writer.write("\n");
            }
        } catch (IOException e) {
            System.out.println(e.getMessage());
        }
    }

    public static ArrayList<String> convert(ArrayList<String> lines) {
        ArrayList<String> res = new ArrayList<>();
        createBody(res, true);
        for (int j = 0; j < lines.size(); j++) {
            if (isHeading(lines, j)) {
                headings(lines, j, res);
                j--;
            } else if (lines.get(j).trim().isEmpty()) {
                lines.remove(j);
                j--;
            } else if (isListItem(lines, j)) {
                listItems(lines, j, res);
                j--;
            } else if (isBlockquote(lines, j)) {
                blockquotes(lines, j, res);
                j--;
            } else if (isHr(lines, j)) {
                hr(lines, j, res);
                j--;
            } else if (isPreCode(lines, j)) {
                preCode(lines, j, res);
                j--;
            } else {
                paragraphs(lines, j, res);
                j--;
            }
        }
        createBody(res, false);
        return res;
    }

    public static void createBody(ArrayList<String> res, boolean isHeader) {
        if (isHeader) {
            res.add("<!DOCTYPE html>");
            res.add("<html>");
            res.add("<head><meta charset=\"UTF-8\"><title>Converted Document</title></head>");
            res.add("<body>");
        } else {
            res.add("</body>");
            res.add("</html>");
        }
    }

    public static void headings(ArrayList<String> lines, int j, ArrayList<String> res) {
        String ln = lines.get(j);
        char[] headingCharacters = ln.toCharArray();
        int cnt = 0;
        for (char c : headingCharacters) {
            if (c == '#') {
                cnt++;
            } else {
                break;
            }
        }
        ln = parseInline(ln.substring(cnt).trim());
        res.add("<h" + cnt + ">" + ln + "</h" + cnt + ">");
        lines.remove(j);
    }

    public static boolean isHeading(ArrayList<String> lines, int j) {
        String ln = lines.get(j);
        int cnt = 0;
        for (char c : ln.toCharArray()) {
            if (c == '#') {
                cnt++;
            } else {
                break;
            }
        }
        return cnt >= 1 && cnt <= 6 && cnt + 1 < ln.length()
                && ln.charAt(cnt) == ' ' && !ln.substring(cnt + 1).isBlank();
    }

    public static void listItems(ArrayList<String> lines, int j, ArrayList<String> res) {
        ArrayList<String> items = new ArrayList<>();
        while (j < lines.size() && isListItem(lines, j)) {
            items.add("  <li>" + parseInline(lines.get(j).substring(2).trim()) + "</li>");
            lines.remove(j);
        }

        res.add("<ul>");
        for (String x : items) res.add(x);
        res.add("</ul>");
    }

    public static boolean isListItem(ArrayList<String> lines, int j) {
        String ln = lines.get(j);
        return (ln.startsWith("- ") || ln.startsWith("* "))
                && ln.length() > 2
                && !ln.substring(2).isBlank();
    }

    public static void blockquotes(ArrayList<String> lines, int j, ArrayList<String> res) {
        StringBuilder all = new StringBuilder();
        StringBuilder quoteText = new StringBuilder();
        while (j < lines.size() && isBlockquote(lines, j)) {
            if (lines.get(j).substring(1).trim().isEmpty()) {
                if (!quoteText.isEmpty()) {
                    all.append("<p>" + parseInline(quoteText.toString().trim()) + "</p>");
                    quoteText.setLength(0);
                }
            } else {
                quoteText.append(lines.get(j).substring(2).trim()).append(" ");
            }
            lines.remove(j);
        }

        if (!quoteText.isEmpty()) all.append("<p>" + parseInline(quoteText.toString().trim()) + "</p>");
        if (!all.isEmpty()) {
            res.add("<blockquote>" + all + "</blockquote>");
        }
    }

    public static boolean isBlockquote(ArrayList<String> lines, int j) {
        return lines.get(j).stripTrailing().equals(">")
                || (lines.get(j).length() > 2 && lines.get(j).charAt(0) == '>'
                && lines.get(j).charAt(1) == ' ' && !lines.get(j).substring(2).isBlank());
    }

    public static void hr(ArrayList<String> lines, int j, ArrayList<String> res) {
        res.add("<hr>");
        lines.remove(j);
    }

    public static boolean isHr(ArrayList<String> lines, int j) {
        return lines.get(j).stripTrailing().equals("---");
    }

    public static void preCode(ArrayList<String> lines, int j, ArrayList<String> res) {
        ArrayList<String> arr = new ArrayList<>();
        lines.remove(j);
        while (j < lines.size()) {
            if (lines.get(j).stripTrailing().equals("```")) {
                lines.remove(j);
                break;
            }
            arr.add(escapeHTML(lines.get(j)));
            lines.remove(j);
        }
        res.add("<pre><code>" + String.join("\n", arr) + "</code></pre>");
    }

    public static boolean isPreCode(ArrayList<String> lines, int j) {
        return lines.get(j).startsWith("```") && lines.get(j).indexOf("```", 3) == -1;
    }

    public static void paragraphs(ArrayList<String> lines, int j, ArrayList<String> res) {
        StringBuilder paragraphText = new StringBuilder();
        while (j < lines.size() && !lines.get(j).trim().isEmpty()
                && !isHeading(lines, j)
                && !isListItem(lines, j)
                && !isBlockquote(lines, j)
                && !isHr(lines, j)
                && !isPreCode(lines, j)) {
            paragraphText.append(lines.get(j).trim()).append(" ");
            lines.remove(j);
        }
        res.add("<p>" + parseInline(paragraphText.toString().trim()) + "</p>");
    }

    public static String escapeHTML(String text) {
        text = text.replace("&", "&amp;");
        text = text.replace("<", "&lt;");
        text = text.replace(">", "&gt;");
        return text;
    }

    public static String parseInline(String text) {
        StringBuilder parseText = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            if (i + 1 < text.length() && c == '*' && text.charAt(i + 1) == '*') {
                int ind = i + 2;
                int cp = ind;
                boolean flag = false;
                while (ind + 1 < text.length()) {
                    if (text.charAt(ind) == '*' && text.charAt(ind + 1) == '*') {
                        flag = !text.substring(cp, ind).isBlank()
                                && text.charAt(cp) != ' ' && text.charAt(ind - 1) != ' ';
                        break;
                    }
                    ind++;
                }
                if (flag) {
                    parseText.append("<strong>");
                    parseText.append(escapeHTML(text.substring(cp, ind)));
                    parseText.append("</strong>");
                    i = ind + 1;
                } else {
                    parseText.append("**");
                    i++;
                }
            } else if (c == '*') {
                int ind = i + 1;
                int cp = ind;
                boolean flag = false;
                while (ind < text.length()) {
                    if (text.charAt(ind) == '*') {
                        flag = !text.substring(cp, ind).isBlank()
                                && text.charAt(cp) != ' ' && text.charAt(ind - 1) != ' ';
                        break;
                    }
                    ind++;
                }
                if (flag) {
                    parseText.append("<em>");
                    parseText.append(escapeHTML(text.substring(cp, ind)));
                    parseText.append("</em>");
                    i = ind;
                } else {
                    parseText.append("*");
                }
            } else if (c == '`') {
                int ind = i + 1;
                int cp = ind;
                boolean flag = false;
                while (ind < text.length()) {
                    if (text.charAt(ind) == '`') {
                        flag = !text.substring(cp, ind).isBlank();
                        break;
                    }
                    ind++;
                }
                if (flag) {
                    parseText.append("<code>");
                    parseText.append(escapeHTML(text.substring(cp, ind)));
                    parseText.append("</code>");
                    i = ind;
                } else {
                    parseText.append("`");
                }
            } else if (c == '[') {
                int ind = i + 1;
                int cp = ind;
                boolean flag = false;
                while (ind < text.length()) {
                    if (text.charAt(ind) == ']') {
                        flag = !text.substring(cp, ind).isBlank()
                                && text.charAt(cp) != ' ' && text.charAt(ind - 1) != ' ';
                        break;
                    }
                    ind++;
                }
                int end = ind;

                boolean secondFlag = false;
                int start = 0;
                if (flag && ind + 1 < text.length() && text.charAt(ind + 1) == '(') {
                    start = ind + 1;
                    ind += 2;
                    while (ind < text.length()) {
                        if (text.charAt(ind) == ')') {
                            secondFlag = !text.substring(start + 1, ind).isBlank()
                                    && text.charAt(start + 1) != ' ' && text.charAt(ind - 1) != ' ';
                            break;
                        }
                        ind++;
                    }
                }

                if (flag && secondFlag) {
                    parseText.append("<a href=\"" +
                            escapeHTML(text.substring(start + 1, ind)).replace("\"", "&quot;") +
                            "\">" + escapeHTML(text.substring(cp, end)) + "</a>");
                    i = ind;
                } else {
                    parseText.append(escapeHTML(String.valueOf(c)));
                }
            } else {
                parseText.append(escapeHTML(String.valueOf(c)));
            }
        }
        return parseText.toString();
    }

}

