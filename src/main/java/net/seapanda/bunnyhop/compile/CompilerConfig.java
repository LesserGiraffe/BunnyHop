/*
 * Copyright 2017 K.Koike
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

package net.seapanda.bunnyhop.compile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.seapanda.bunnyhop.utility.serialization.PathTypeAdapter;

/**
 * コンパイルに関する設定を格納するクラス.
 *
 * @author K.Koike
 */
public class CompilerConfig {

  private static final String LANGUAGE_PLACEHOLDER = "${locale}";

  /** 設定の ID. */
  private final String id;

  /** コンパイルに使用するライブラリのパス. */
  @SerializedName("libs")
  private final ArrayList<Path> libPaths;

  /** コンパイラの拡張要素を記述したファイルのパス. */
  @SerializedName("extensions")
  private final ArrayList<Path> extensionPaths;

  /** メインルーチンの名前. */
  @SerializedName("mainRoutine")
  private final String mainRoutineName;

  /** 出力ファイルのパス. */
  @SerializedName("outFile")
  private final Path outputFilePath;

  /** コンストラクタ (デシリアライズ用). */
  private CompilerConfig() {
    id = "";
    libPaths = new ArrayList<>();
    extensionPaths = new ArrayList<>();
    mainRoutineName = "_bhMain";
    outputFilePath = Path.of("");
  }

  public String getId() {
    return id;
  }

  public List<Path> getLibPaths() {
    return new ArrayList<>(libPaths);
  }

  public List<Path> getExtensionPaths() {
    return new ArrayList<>(extensionPaths);
  }

  public String getMainRoutineName() {
    return mainRoutineName;
  }

  public Path getOutputFilePath() {
    return outputFilePath;
  }

  /**
   * {@code configFilePath} で指定された設定ファイルを読み込み, ID と {@link CompilerConfig} の対応関係を取得する.
   *
   * @param filePath コンパイルに関する設定が書かれたファイルのパス
   * @param language 言語設定
   * @return ID と {@link CompilerConfig} の対応関係を格納したマップ
   * @throws IOException {@code configFilePath} のファイルの読み込みに失敗した場合
   */
  public static Map<String, CompilerConfig> readConfig(Path filePath, String language)
      throws IOException {
    Data data;
    Path basePath = filePath.toAbsolutePath().getParent();
    var pathAdapter = new PathTypeAdapter(basePath, Map.of(LANGUAGE_PLACEHOLDER, language));
    Gson gson = new GsonBuilder()
        .registerTypeAdapter(Path.class, pathAdapter)
        .create();
    try (var jr = gson.newJsonReader(new FileReader(filePath.toString()))) {
      data = gson.fromJson(jr, Data.class);
    }

    return data.configurations.stream()
      .collect(Collectors.toMap(CompilerConfig::getId, Function.identity()));
  }

  /** デシリアライズしたデータを格納するためのクラス. */
  private static class Data {
    private final ArrayList<CompilerConfig> configurations;

    /** コンストラクタ (デシリアライズ用). */
    private Data() {
      configurations = new ArrayList<>();
    }
  }
}
