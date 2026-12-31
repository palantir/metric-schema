/*
 * (c) Copyright 2026 Palantir Technologies Inc. All rights reserved.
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
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.JavaFile;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.TypeSpec;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.lang.model.element.Modifier;

/** Keeps changes to the library version out of the generated metric classes. */
final class VersionGenerator {
    private VersionGenerator() {}

    static List<JavaFile> generate(ClassName accessor, Optional<String> libraryVersion) {
        // Gradle recompiles direct dependents of a changed source file. Only the accessor depends on the value.
        ClassName value = accessor.peerClass(accessor.simpleName() + "Value");
        CodeBlock expression = libraryVersion
                .map(version -> CodeBlock.of("$S", version))
                .orElseGet(() -> CodeBlock.of(
                        "$T.requireNonNullElse($T.class.getPackage().getImplementationVersion(), $S)",
                        Objects.class,
                        value,
                        "unknown"));
        return ImmutableList.of(
                versionClass(accessor, CodeBlock.of("$T.version()", value)), versionClass(value, expression));
    }

    private static JavaFile versionClass(ClassName name, CodeBlock expression) {
        MethodSpec version = MethodSpec.methodBuilder("version")
                .addModifiers(Modifier.STATIC)
                .returns(String.class)
                .addStatement("return $L", expression)
                .build();
        TypeSpec type = TypeSpec.classBuilder(name)
                .addModifiers(Modifier.FINAL)
                .addMethod(MethodSpec.constructorBuilder()
                        .addModifiers(Modifier.PRIVATE)
                        .build())
                .addMethod(version)
                .build();
        return JavaFile.builder(name.packageName(), type)
                .skipJavaLangImports(true)
                .indent("    ")
                .build();
    }
}
