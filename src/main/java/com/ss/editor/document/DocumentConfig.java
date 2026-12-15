package com.ss.editor.document;

import com.ss.rlib.util.VarTable;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/** Read the editor's bundled list of settings and close the supplied stream. */
public final class DocumentConfig {
    private DocumentConfig() {}

    public static VarTable read(InputStream stream) {
        try (stream) {
            var factory = DocumentBuilderFactory.newDefaultInstance();
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var root = factory.newDocumentBuilder().parse(stream).getDocumentElement();
            if (!"list".equals(root.getNodeName())) {
                throw new IllegalArgumentException("Expected a <list> in the editor configuration");
            }
            var settings = VarTable.newInstance();
            settings.parse(root, "set", "name", "value");
            return settings;
        } catch (SAXException | IOException | ParserConfigurationException e) {
            throw new IllegalStateException("Cannot read the editor configuration", e);
        }
    }
}
