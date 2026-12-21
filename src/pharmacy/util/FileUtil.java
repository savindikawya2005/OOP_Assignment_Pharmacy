package pharmacy.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

// Handles activity log reading/writing and exporting receipts or reports to text files.
public class FileUtil {

    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = LOG_DIR + File.separator + "activity_log.txt";
    private static final String EXPORT_DIR = "exports";
    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public static void writeLog(String username, String message) {
        BufferedWriter writer = null;
        try {
            File dir = new File(LOG_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String time = LocalDateTime.now().format(LOG_TIME);
            writer = new BufferedWriter(new FileWriter(LOG_FILE, true));
            writer.write("[" + time + "] " + username + " - " + message);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("Log write error: " + e.getMessage());
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException e) {
                    // ignore
                }
            }
        }
    }

    public static ArrayList<String> readLogs() {
        ArrayList<String> lines = new ArrayList<String>();
        File file = new File(LOG_FILE);
        if (!file.exists()) {
            return lines;
        }

        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            lines.add("Error reading log file: " + e.getMessage());
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    // ignore
                }
            }
        }
        return lines;
    }

    public static File exportTextFile(String prefix, String extension, String content) throws IOException {
        File dir = new File(EXPORT_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String fileName = prefix + "_" + LocalDateTime.now().format(FILE_TIME) + "." + extension;
        File outFile = new File(dir, fileName);

        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(outFile));
            writer.write(content);
            return outFile;
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException e) {
                    // ignore
                }
            }
        }
    }
}
