/*
 * (c) Copyright 2019 Palantir Technologies Inc. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.palantir.metric.schema;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.palantir.goethe.Goethe;
import com.palantir.metric.schema.model.ImplementationVisibility;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.JavaFile;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;

public final class JavaGenerator {
    // TODO(forozco): consider splitting this out into an API package
    /**
     * Specifies under which package Java classes should be generated.
     */
    private static final String JAVA_PACKAGE = "javaPackage";

    /**
     * Specifies visibility of generated Utility class. Defaults to public
     */
    private static final String JAVA_VISIBILITY = "javaVisibility";

    @CanIgnoreReturnValue
    public static List<Path> generate(JavaGeneratorArgs args) {
        List<MetricSchema> schemas = SchemaParser.get().parseFile(args.input());
        Map<String, ClassName> versionClasses = versionClasses(args, schemas);
        ImmutableList.Builder<Path> files = ImmutableList.builder();
        for (MetricSchema schema : schemas) {
            String packageName = getPackage(args, schema);
            schema.getNamespaces().forEach((namespace, metrics) -> {
                JavaFile utility = UtilityGenerator.generateUtilityClass(
                        namespace,
                        metrics,
                        args.libraryName(),
                        versionClasses.get(packageName),
                        packageName,
                        getVisibility(schema));
                files.add(Goethe.formatAndEmit(utility, args.output()));
            });
        }
        if (args.libraryName().isPresent()) {
            for (ClassName versionClass : versionClasses.values()) {
                VersionGenerator.generate(versionClass, args.libraryVersion())
                        .forEach(file -> files.add(Goethe.formatAndEmit(file, args.output())));
            }
        }
        return files.build();
    }

    private static Map<String, ClassName> versionClasses(JavaGeneratorArgs args, List<MetricSchema> schemas) {
        // Use the first utility name in each package so independent libraries sharing a package get distinct helpers.
        return schemas.stream()
                .flatMap(schema -> schema.getNamespaces().entrySet().stream().map(entry -> {
                    String name = entry.getValue().getShortName().orElseGet(entry::getKey);
                    return ClassName.get(getPackage(args, schema), UtilityGenerator.className(name) + "Version");
                }))
                .collect(ImmutableMap.toImmutableMap(
                        ClassName::packageName,
                        name -> name,
                        BinaryOperator.minBy(Comparator.comparing(ClassName::simpleName))));
    }

    private static String getPackage(JavaGeneratorArgs args, MetricSchema schema) {
        return Optional.ofNullable(schema.getOptions().get(JAVA_PACKAGE)).orElseGet(args::defaultPackageName);
    }

    private static ImplementationVisibility getVisibility(MetricSchema schema) {
        return Optional.ofNullable(schema.getOptions().get(JAVA_VISIBILITY))
                .map(ImplementationVisibility::fromString)
                .orElse(ImplementationVisibility.PUBLIC);
    }

    private JavaGenerator() {}
}
