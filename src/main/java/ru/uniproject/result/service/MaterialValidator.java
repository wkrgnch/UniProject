package ru.uniproject.result.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import org.apache.pdfbox.Loader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

@Component
public class MaterialValidator {

    private static final long UNPACKED_LIMIT = 256L * 1024 * 1024;
    private static final int XML_LIMIT = 4 * 1024 * 1024;
    private final DataSize limit;

    public MaterialValidator(@Value("${spring.servlet.multipart.max-file-size:50MB}") String size) {
        limit = DataSize.parse(size);
    }

    public long limitMb() {
        return limit.toMegabytes();
    }

    public byte[] read(MultipartFile file, Material material) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Выберите непустой файл.");
        }
        if (file.getSize() > limit.toBytes()) {
            throw new IllegalArgumentException("Размер файла превышает " + limitMb() + " МБ.");
        }
        String name = file.getOriginalFilename();
        if (name == null || name.length() > 255 || name.startsWith(".")
                || name.contains("/") || name.contains("\\") || name.contains(":")
                || name.chars().anyMatch(Character::isISOControl)
                || !name.toLowerCase(Locale.ROOT).endsWith(material.getExtension())) {
            throw new IllegalArgumentException("Проверьте имя и расширение файла. Ожидается " + material.getExtension());
        }

        try {
            byte[] data = file.getBytes();
            if (material == Material.REPORT ? validPdf(data) : validPresentation(data)) {
                return data;
            }
        } catch (IOException | XMLStreamException | RuntimeException ex) {
            throw new IllegalArgumentException("Не удалось прочитать документ. Проверьте формат и защиту паролем.", ex);
        }
        throw new IllegalArgumentException("Содержимое файла не соответствует формату или файл защищён.");
    }

    private boolean validPdf(byte[] data) throws IOException {
        if (data.length < 5 || data[0] != '%' || data[1] != 'P' || data[2] != 'D'
                || data[3] != 'F' || data[4] != '-') {
            return false;
        }
        try (var document = Loader.loadPDF(data)) {
            return !document.isEncrypted() && document.getNumberOfPages() > 0;
        }
    }

    private boolean validPresentation(byte[] data) throws IOException, XMLStreamException {
        boolean types = false;
        boolean presentation = false;
        boolean slides = false;
        int entries = 0;
        long total = 0;
        byte[] buffer = new byte[8192];

        // Ограничиваем объём распаковки. Содержимое архива не записывается на диск.
        try (var archive = new ZipInputStream(new ByteArrayInputStream(data))) {
            ZipEntry entry;
            while ((entry = archive.getNextEntry()) != null) {
                String name = entry.getName();
                if (++entries > 10000 || name.toLowerCase(Locale.ROOT).endsWith("vbaproject.bin")) {
                    return false;
                }
                boolean manifest = name.equals("[Content_Types].xml");
                boolean main = name.equals("ppt/presentation.xml");
                boolean slide = !slides && name.matches("ppt/slides/slide[0-9]+[.]xml");
                var xml = new ByteArrayOutputStream();
                int count;
                while ((count = archive.read(buffer)) != -1) {
                    total += count;
                    if (total > UNPACKED_LIMIT) {
                        return false;
                    }
                    if (manifest || main || slide) {
                        if (xml.size() + count > XML_LIMIT) {
                            return false;
                        }
                        xml.write(buffer, 0, count);
                    }
                }
                if (manifest) {
                    types = validXml(xml.toByteArray(), "Types");
                } else if (main) {
                    presentation = validXml(xml.toByteArray(), "presentation");
                } else if (slide) {
                    slides = validXml(xml.toByteArray(), "sld");
                }
            }
        }
        return types && presentation && slides;
    }

    private boolean validXml(byte[] bytes, String root) throws XMLStreamException {
        var factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        var reader = factory.createXMLStreamReader(new ByteArrayInputStream(bytes));
        boolean found = false;
        boolean contentType = !"Types".equals(root);
        try {
            while (reader.hasNext()) {
                if (reader.next() != XMLStreamConstants.START_ELEMENT) {
                    continue;
                }
                if (!found && !root.equals(reader.getLocalName())) {
                    return false;
                }
                found = true;
                if ("Override".equals(reader.getLocalName())
                        && "/ppt/presentation.xml".equals(reader.getAttributeValue(null, "PartName"))
                        && (Material.PRESENTATION.getMime() + ".main+xml")
                                .equals(reader.getAttributeValue(null, "ContentType"))) {
                    contentType = true;
                }
            }
            return found && contentType;
        } finally {
            reader.close();
        }
    }
}
