package ca.venn.deposit.io;

import java.io.IOException;

public interface OutputWriter {
    void write(String line) throws IOException;
}
