/*
 * Copyright 2026 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.glaforge.gemini.schema;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.OptBoolean;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FromClassTest {

    @Test
    public void testFromClass() {
        Schema schema = GSchema.fromClass(Person.class);
        String json = GSchema.toJson(schema);
        assertTrue(json.contains("\"type\" : \"integer\""), "Missing integer type");
        assertTrue(json.contains("\"enum\" : [ \"ACTIVE\", \"INACTIVE\" ]"), "Missing enum");
        assertTrue(json.contains("\"street\" : {"), "Missing nested address street");
        assertFalse(json.contains("\"required\""), "Fields should be optional by default");
    }

    @Test
    public void testArrayAndCollection() {
        Schema schema = GSchema.fromClass(Container.class);
        String json = GSchema.toJson(schema);

        // Check for List
        assertTrue(json.contains("\"list\" : {"), "Missing list field");

        // Check for Array
        assertTrue(json.contains("\"array\" : {"), "Missing array field");
    }

    static class Container {
        public List<String> list;
        public String[] array;
    }

    @Test
    public void testInheritance() {
        Schema schema = GSchema.fromClass(Employee.class);
        String json = GSchema.toJson(schema);

        // Check for subclass field
        assertTrue(json.contains("\"employeeId\" : {"), "Missing subclass field employeeId");
        // Check for superclass field
        assertTrue(json.contains("\"name\" : {"), "Missing superclass field name");
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testDescriptionAnnotation() {
        Schema schema = GSchema.fromClass(DescribedRecipe.class);
        Map<String, Object> map = schema.toMap();

        assertEquals("A cooking recipe", map.get("description"));
        Map<String, Object> props = (Map<String, Object>) map.get("properties");
        Map<String, Object> nameProp = (Map<String, Object>) props.get("name");
        Map<String, Object> ingredientsProp = (Map<String, Object>) props.get("ingredients");

        assertEquals("The recipe title", nameProp.get("description"));
        assertEquals("List of ingredients", ingredientsProp.get("description"));
        assertNull(map.get("required"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testJsonSchemaAnnotationConstraints() {
        Schema schema = GSchema.fromClass(AnnotatedRecipe.class);
        Map<String, Object> map = schema.toMap();

        assertEquals("Recipe", map.get("title"));
        assertEquals("A detailed cooking recipe", map.get("description"));
        assertEquals(false, map.get("additionalProperties"));
        assertEquals(List.of("recipe_name", "servings"), map.get("required"));

        Map<String, Object> props = (Map<String, Object>) map.get("properties");
        assertFalse(props.containsKey("internalCache"));
        assertFalse(props.containsKey("name"));

        Map<String, Object> recipeName = (Map<String, Object>) props.get("recipe_name");
        assertEquals("string", recipeName.get("type"));
        assertEquals("Recipe Name", recipeName.get("title"));
        assertEquals("The title of the recipe", recipeName.get("description"));

        Map<String, Object> servings = (Map<String, Object>) props.get("servings");
        assertEquals("integer", servings.get("type"));
        assertEquals(1.0, servings.get("minimum"));
        assertEquals(20.0, servings.get("maximum"));
        assertEquals(List.of(1.0, 2.0, 4.0, 8.0), servings.get("enum"));

        Map<String, Object> temperature = (Map<String, Object>) props.get("temperature");
        assertEquals("number", temperature.get("type"));
        assertEquals(-40.5, temperature.get("minimum"));
        assertEquals(0.0, temperature.get("maximum"));

        Map<String, Object> difficulty = (Map<String, Object>) props.get("difficulty");
        assertEquals(List.of("easy", "medium", "hard"), difficulty.get("enum"));

        Map<String, Object> createdAt = (Map<String, Object>) props.get("createdAt");
        assertEquals("date-time", createdAt.get("format"));
        assertEquals(List.of("string", "null"), List.of((String[]) createdAt.get("type")));

        Map<String, Object> ingredients = (Map<String, Object>) props.get("ingredients");
        assertEquals("array", ingredients.get("type"));
        assertEquals(1, ingredients.get("minItems"));
        assertEquals(15, ingredients.get("maxItems"));

        Map<String, Object> tags = (Map<String, Object>) props.get("tags");
        assertEquals("array", tags.get("type"));
        assertEquals(0, tags.get("minItems"));
        assertEquals(5, tags.get("maxItems"));

        // Verify JSON round-trip compatibility
        String json = GSchema.toJson(schema);
        Schema reparsed = GSchema.fromJson(json);
        assertEquals(json, GSchema.toJson(reparsed));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testAdditionalPropertiesTrueAndNestedOverrides() {
        Schema schema = GSchema.fromClass(CustomerOrder.class);
        Map<String, Object> map = schema.toMap();

        assertEquals(true, map.get("additionalProperties"));
        Map<String, Object> props = (Map<String, Object>) map.get("properties");

        Map<String, Object> shipping = (Map<String, Object>) props.get("shippingAddress");
        assertEquals("Where to ship the package", shipping.get("description"));

        Map<String, Object> billing = (Map<String, Object>) props.get("billingAddress");
        assertEquals("A postal mailing address", billing.get("description"));
    }

    @Test
    public void testInvalidNumericEnumThrows() {
        assertThrows(IllegalArgumentException.class, () -> GSchema.fromClass(InvalidNumericEnum.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testJacksonAnnotationsOnRecord() {
        Schema schema = GSchema.fromClass(JacksonBook.class);
        Map<String, Object> map = schema.toMap();

        assertEquals("A book entry in the catalog", map.get("description"));
        assertEquals(List.of("book_title", "pages"), map.get("required"));

        Map<String, Object> props = (Map<String, Object>) map.get("properties");
        assertEquals(List.of("book_title", "author", "pages", "rating"), new ArrayList<>(props.keySet()));
        assertFalse(props.containsKey("secretNotes"));
        assertFalse(props.containsKey("internalId"));

        Map<String, Object> titleProp = (Map<String, Object>) props.get("book_title");
        assertEquals("Title of the book", titleProp.get("description"));

        Map<String, Object> authorProp = (Map<String, Object>) props.get("author");
        assertEquals("Author full name", authorProp.get("description"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testJacksonPropertyOrderAlphabetic() {
        Schema schema = GSchema.fromClass(AlphabeticRecord.class);
        Map<String, Object> props = (Map<String, Object>) schema.toMap().get("properties");
        assertEquals(List.of("alpha", "beta", "gamma"), new ArrayList<>(props.keySet()));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testJacksonAnnotationsOnPojoGettersAndInheritance() {
        Schema schema = GSchema.fromClass(AnnotatedPojoChild.class);
        Map<String, Object> map = schema.toMap();

        assertEquals(List.of("full_name"), map.get("required"));
        Map<String, Object> props = (Map<String, Object>) map.get("properties");
        assertTrue(props.containsKey("full_name"));
        assertTrue(props.containsKey("is_active"));
        assertTrue(props.containsKey("kept"));
        assertFalse(props.containsKey("ignoredFromBase"));
        assertFalse(props.containsKey("ignoredByGetter"));

        Map<String, Object> fullName = (Map<String, Object>) props.get("full_name");
        assertEquals("The user's full name", fullName.get("description"));

        Map<String, Object> active = (Map<String, Object>) props.get("is_active");
        assertEquals("Whether the account is active", active.get("description"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testEnumAnnotations() {
        Schema schema = GSchema.fromClass(Priority.class);
        Map<String, Object> map = schema.toMap();

        assertEquals("string", map.get("type"));
        assertEquals("Task priority level", map.get("description"));
        assertEquals("Priority", map.get("title"));
        assertEquals(List.of("low_priority", "MEDIUM", "urgent"), map.get("enum"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testMixedAnnotationsAndPrecedence() {
        Schema schema = GSchema.fromClass(MixedPrecedenceRecord.class);
        Map<String, Object> map = schema.toMap();

        assertEquals("JsonSchema class description wins", map.get("description"));
        assertEquals(List.of("schema_name", "jackson_name"), map.get("required"));

        Map<String, Object> props = (Map<String, Object>) map.get("properties");
        assertTrue(props.containsKey("schema_name"));
        assertFalse(props.containsKey("ignored_jackson_name"));

        Map<String, Object> first = (Map<String, Object>) props.get("schema_name");
        assertEquals("JsonSchema description wins", first.get("description"));

        Map<String, Object> second = (Map<String, Object>) props.get("jackson_name");
        assertEquals("Description annotation wins over Jackson", second.get("description"));
        assertEquals(1.0, second.get("minimum"));
        assertEquals(10.0, second.get("maximum"));
    }

    enum Status {
        ACTIVE, INACTIVE
    }

    @JsonClassDescription("Ignored by @Description")
    @Description("Task priority level")
    @JsonSchema(title = "Priority")
    enum Priority {
        @JsonProperty("low_priority")
        LOW,
        MEDIUM,
        @JsonSchema(name = "urgent")
        @JsonProperty("high_priority")
        HIGH,
        @JsonIgnore
        DEPRECATED,
        @JsonSchema(ignore = true)
        INTERNAL
    }

    record Person(
            String name,
            int age,
            Status status,
            List<String> hobbies,
            Address address
    ) {}

    record Address(
            String street,
            int number
    ) {}

    @Description("A postal mailing address")
    record DescribedAddress(
            String street,
            String city
    ) {}

    @JsonSchema(additionalProperties = JsonSchema.AdditionalProperties.TRUE)
    record CustomerOrder(
            @Description("Where to ship the package")
            DescribedAddress shippingAddress,
            DescribedAddress billingAddress
    ) {}

    @Description("A cooking recipe")
    record DescribedRecipe(
            @Description("The recipe title")
            String name,
            @Description("List of ingredients")
            List<String> ingredients
    ) {}

    @JsonSchema(
            title = "Recipe",
            description = "A detailed cooking recipe",
            additionalProperties = JsonSchema.AdditionalProperties.FALSE
    )
    record AnnotatedRecipe(
            @JsonSchema(
                    name = "recipe_name",
                    title = "Recipe Name",
                    description = "The title of the recipe",
                    required = true
            )
            String name,
            @JsonSchema(min = 1, max = 20, enumValues = {"1", "2", "4", "8"}, required = true)
            int servings,
            @JsonSchema(min = -40.5, max = 0)
            double temperature,
            @JsonSchema(enumValues = {"easy", "medium", "hard"})
            String difficulty,
            @JsonSchema(format = "date-time", nullable = true)
            String createdAt,
            @JsonSchema(minItems = 1, maxItems = 15)
            List<String> ingredients,
            @JsonSchema(minItems = 0, maxItems = 5)
            String[] tags,
            @JsonSchema(ignore = true)
            String internalCache
    ) {}

    record InvalidNumericEnum(
            @JsonSchema(enumValues = {"1", "not-a-number"})
            int count
    ) {}

    @JsonClassDescription("A book entry in the catalog")
    @JsonPropertyOrder({"book_title", "author", "pages", "rating"})
    @JsonIgnoreProperties({"internalId"})
    record JacksonBook(
            double rating,
            @JsonProperty(isRequired = OptBoolean.TRUE)
            int pages,
            @JsonPropertyDescription("Author full name")
            @JsonProperty(isRequired = OptBoolean.FALSE)
            String author,
            @JsonProperty(value = "book_title", required = true)
            @JsonPropertyDescription("Title of the book")
            String title,
            @JsonIgnore
            String secretNotes,
            String internalId
    ) {}

    @JsonPropertyOrder(alphabetic = true)
    record AlphabeticRecord(
            String gamma,
            String alpha,
            String beta
    ) {}

    @JsonIgnoreProperties({"ignoredFromBase"})
    static class AnnotatedPojoBase {
        private String ignoredFromBase;
    }

    static class AnnotatedPojoChild extends AnnotatedPojoBase {
        private String fullName;
        private boolean active;
        private String ignoredByGetter;
        @JsonIgnore(false)
        private String kept;

        @JsonProperty(value = "full_name", required = true)
        @JsonPropertyDescription("The user's full name")
        public String getFullName() {
            return fullName;
        }

        @JsonProperty("is_active")
        @Description("Whether the account is active")
        public boolean isActive() {
            return active;
        }

        @JsonIgnore
        public String getIgnoredByGetter() {
            return ignoredByGetter;
        }

        public String getKept() {
            return kept;
        }
    }

    @JsonClassDescription("Jackson class description")
    @Description("Description annotation")
    @JsonSchema(description = "JsonSchema class description wins")
    record MixedPrecedenceRecord(
            @JsonProperty("ignored_jackson_name")
            @JsonPropertyDescription("Jackson field description")
            @Description("Description annotation")
            @JsonSchema(name = "schema_name", description = "JsonSchema description wins", required = true)
            String first,
            @JsonProperty(value = "jackson_name", required = true)
            @JsonPropertyDescription("Jackson field description")
            @Description("Description annotation wins over Jackson")
            @JsonSchema(min = 1, max = 10)
            int second
    ) {}

    static class BaseEntity {
        public String name;
    }

    static class Employee extends BaseEntity {
        public String employeeId;
    }
}
