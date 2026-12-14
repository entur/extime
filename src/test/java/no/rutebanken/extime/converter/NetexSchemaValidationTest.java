package no.rutebanken.extime.converter;

import com.google.common.collect.Lists;
import jakarta.xml.bind.JAXBElement;
import no.rutebanken.extime.ExtimeSpringBootTestBase;
import no.rutebanken.extime.fixtures.LineDataSetFixture;
import no.rutebanken.extime.model.LineDataSet;
import no.rutebanken.extime.netex.NetexMarshaller;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.rutebanken.netex.model.PublicationDeliveryStructure;
import org.rutebanken.netex.validation.NeTExValidator;
import org.springframework.beans.factory.annotation.Autowired;

import javax.xml.transform.stream.StreamSource;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static no.rutebanken.extime.Constants.NETEX_PROFILE_VERSION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * The exported documents declare NeTEx 1.16, so they have to be valid against the NeTEx 1.16 schema.
 * The documents are validated as written to disk, which is what marduk receives.
 */
class NetexSchemaValidationTest extends ExtimeSpringBootTestBase {

    private static NeTExValidator netex116Validator;

    @Autowired
    private LineDataToNetexConverter lineDataToNetexConverter;

    @Autowired
    private CommonDataToNetexConverter commonDataToNetexConverter;

    @Autowired
    private NetexMarshaller netexMarshaller;

    @BeforeAll
    static void loadSchema() throws Exception {
        netex116Validator = NeTExValidator.getNeTExValidator(NeTExValidator.NetexVersion.v1_16);
    }

    @Test
    void theDeclaredVersionIsNetex116() {
        assertThat(NETEX_PROFILE_VERSION).isEqualTo("1.16:NO-NeTEx-networktimetable:1.6");
    }

    @Test
    void theLineFileIsValidAgainstTheNetex116Schema(@TempDir Path directory) {
        List<Pair<String, Integer>> routeJourneyPairs = Lists.newArrayList(Pair.of("OSL-BGO", 1), Pair.of("BGO-OSL", 1));
        LineDataSet lineDataSet = LineDataSetFixture.createLineDataSet("DY", "OSL-BGO", routeJourneyPairs);

        assertValidNetex116(lineDataToNetexConverter.convertToNetex(lineDataSet), directory.resolve("line.xml"));
    }

    @Test
    void theCommonFileIsValidAgainstTheNetex116Schema(@TempDir Path directory) {
        assertValidNetex116(commonDataToNetexConverter.convertToNetex(Map.of()), directory.resolve("common.xml"));
    }

    private void assertValidNetex116(JAXBElement<PublicationDeliveryStructure> publicationDelivery, Path file) {
        assertThat(publicationDelivery.getValue().getVersion()).isEqualTo(NETEX_PROFILE_VERSION);
        netexMarshaller.marshalToFile(publicationDelivery, file);
        assertThatCode(() -> netex116Validator.validate(new StreamSource(file.toFile()))).doesNotThrowAnyException();
    }
}
