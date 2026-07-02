package lv.bootcamp.shelter.task5;

import lv.bootcamp.shelter.model.Animal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Task 5: Nested test classes for CSV parsing
 * <p>
 * Practice:
 * - @Nested to organize by scenario
 * - @DisplayName for readable output
 * - Testing Optional results (isPresent, isEmpty)
 * - Testing file I/O with temp files
 * <p>
 * Instructions:
 * Write tests for AnimalCsvParser. Use @Nested classes to group tests by scenario.
 * For file-based tests, use Files.createTempFile() and Files.writeString() to create test data.
 */
@DisplayName("AnimalCsvParser")
class AnimalCsvParserTest {

    private AnimalCsvParser parser;

    @BeforeEach
    void setUp() {
        parser = new AnimalCsvParser();
    }

    // ==================== parseRow tests ====================

    @Nested
    @DisplayName("When parsing valid rows")
    class ValidRows {

        @Test
        @DisplayName("parses a complete row into an Animal")
        void shouldParseCompleteRow() {
            Optional<Animal> result = parser.parseRow("Buddy,Dog,3,true,2026-01-15");

            assertTrue(result.isPresent());
            assertThat(result.get()).extracting(Animal::getName).isEqualTo("Buddy");
            assertThat(result.get()).extracting(Animal::getSpecies).isEqualTo("Dog");
            assertThat(result.get()).extracting(Animal::getAge).isEqualTo(3);
            assertThat(result.get()).extracting(Animal::isVaccinated).isEqualTo(true);
            assertThat(result.get()).extracting(Animal::getIntakeDate).isEqualTo(LocalDate.of(2026, 1, 15));
        }

        @Test
        @DisplayName("trims whitespace from fields")
        void shouldTrimWhitespace() {
            Optional<Animal> result = parser.parseRow("  Buddy , Dog , 3 , true , 2026-01-15 ");

            assertTrue(result.isPresent());
            assertThat(result.get()).extracting(Animal::getName).isEqualTo("Buddy");
        }

        @Test
        @DisplayName("parses vaccinated=false correctly")
        void shouldParseFalseVaccination() {
            Optional<Animal> result = parser.parseRow("Buddy,Dog,3,false,2026-01-15");

            assertTrue(result.isPresent());
            assertThat(result.get()).extracting(Animal::isVaccinated).isEqualTo(false);
        }
    }

    @Nested
    @DisplayName("When parsing malformed rows")
    class MalformedRows {

        @ParameterizedTest
        @CsvSource({
                "null",
                "'   '",
                "Buddy,Dog,3",
                ",Dog,3,true,2026-01-15",
                "Buddy,Dog,old,true,2026-01-15",
                "Buddy,Dog,-1,true,2026-01-15",
                "Buddy,Dog,3,true,not-a-date"
        })
        @DisplayName("returns empty for malformed input")
        void shouldReturnEmptyForMalformedInput(String input) {
            Optional<Animal> result = parser.parseRow("null".equals(input) ? null : input);

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("When handling edge cases")
    class EdgeCases {

        @Test
        @DisplayName("handles vaccinated field as any non-true string → false")
        void shouldTreatNonTrueAsFalse() {
            Optional<Animal> result = parser.parseRow("Buddy,Dog,3,maybe,2026-01-15");

            assertTrue(result.isPresent());
            assertThat(result.get()).extracting(Animal::isVaccinated).isEqualTo(false);
        }

        @Test
        @DisplayName("handles age 0 as valid")
        void shouldAcceptAgeZero() {
            Optional<Animal> result = parser.parseRow("Buddy,Dog,0,true,2026-01-15");

            assertTrue(result.isPresent());
            assertThat(result.get()).extracting(Animal::getAge).isEqualTo(0);
        }
    }

    // ==================== parseFile tests ====================

    @Nested
    @DisplayName("When parsing a CSV file")
    class ParseFile {

        @Test
        @DisplayName("parses valid rows and counts skipped rows")
        void shouldParseFileAndCountSkipped() throws IOException {
            Path tempFile = Files.createTempFile("test-intake", ".csv");
            Animal animal = new Animal("Buddy", "Dog", 3, true, LocalDate.of(2026, 1, 15));
            String content = "name,species,age,vaccinated,intakeDate\n" +
                    animal.getName() + "," + animal.getSpecies() + "," + animal.getAge() + "," + animal.isVaccinated() + "," + animal.getIntakeDate() + "\n";
            Animal animal1 = new Animal("Luna", "Cat", 2, true, LocalDate.of(2026, 1, 10));
            Animal animal2 = new Animal("Max", "Dog", 5, false, LocalDate.of(2026, 1, 20));
            Animal malformed = new Animal("Buddy    ", "Do  g", 3, true, LocalDate.of(2026, 1, 15));
            content += animal1.getName() + "," + animal1.getSpecies() + "," + animal1.getAge() + "," + animal1.isVaccinated() + "," + animal1.getIntakeDate() + "\n";
            content += animal2.getName() + "," + animal2.getSpecies() + "," + animal2.getAge() + "," + animal2.isVaccinated() + "," + animal2.getIntakeDate() + "\n";
            content += malformed.getName() + "," + malformed.getSpecies() + ";" + malformed.getAge() + "," + malformed.isVaccinated() + "," + malformed.getIntakeDate() + "\n";
            Files.writeString(tempFile, content, StandardCharsets.UTF_8);

            AnimalCsvParser.ParseResult result = parser.parseFile(tempFile);

            assertThat(result.animals()).hasSize(3);
            assertThat(result.skippedRows()).isEqualTo(1);

            Files.deleteIfExists(tempFile);
        }

        @Test
        @DisplayName("returns empty result for file with only a header")
        void shouldReturnEmptyForHeaderOnly() throws IOException {
            Path tempFile = Files.createTempFile("test-intake", ".csv");
            Files.writeString(tempFile, "name,species,age,vaccinated,intakeDate\n", StandardCharsets.UTF_8);

            AnimalCsvParser.ParseResult result = parser.parseFile(tempFile);

            assertThat(result.animals()).isEmpty();
            assertThat(result.skippedRows()).isZero();

            Files.deleteIfExists(tempFile);
        }

        @Test
        @DisplayName("throws IOException for non-existent file")
        void shouldThrowForMissingFile() {
            assertThrows(IOException.class, () -> parser.parseFile(Path.of("does-not-exist.csv")));
        }
    }
}
