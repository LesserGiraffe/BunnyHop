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

package net.seapanda.bunnyhop.launch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;

/**
 * マニフェストファイルに記述された, ノードが使用する各種ファイルおよびディレクトリの絶対パスを格納するクラス.
 *
 * @author K.Koike
 */
class NodeManifest {

  private static final Path initPath = Path.of("");

  public final Model model;
  public final EventHandler eventHandler;
  public final View view;
  public final Locales locales;

  /** コンストラクタ (デシリアライズ用). */
  private NodeManifest() {
    model = new Model();
    eventHandler = new EventHandler();
    view = new View();
    locales = new Locales();
  }

  /** ノードのモデルを定義したファイルおよびディレクトリのパスをまとめたクラス. */
  public static class Model {
    /** ノードを定義したファイルを格納したディレクトリのパス. */
    public final Path nodeDir;
    /** コネクタを定義したファイルを格納したディレクトリのパス. */
    public final Path connectorDir;
    /** ノード選択リストを定義したファイルのパス. */
    public final Path templateNodeList;

    /** コンストラクタ (デシリアライズ用). */
    private Model() {
      nodeDir = initPath;
      connectorDir = initPath;
      templateNodeList = initPath;
    }
  }

  /** イベントハンドラを定義したファイルおよびディレクトリのパスをまとめたクラス. */
  public static class EventHandler {
    /** イベントハンドラを格納したディレクトリのパス. */
    public final Path dir;
    /** イベントハンドラ全体で使用するユーティリティオブジェクトを生成するスクリプトのファイル名. */
    public final String bhUtility;

    /** コンストラクタ (デシリアライズ用). */
    private EventHandler() {
      dir = initPath;
      bhUtility = "";
    }
  }

  /** ノードのビューに関するファイルおよびディレクトリのパスをまとめたクラス. */
  public static class View {
    /** ノードのスタイルを記述したファイルを格納したディレクトリのパス. */
    public final Path styleDir;
    /** CSS ファイルを格納したディレクトリのパス. */
    public final Path cssDir;
    /** プライベートテンプレートを作成するボタンを定義した FXML ファイルのパス. */
    public final Path privateTemplateButton;

    /** コンストラクタ (デシリアライズ用). */
    private View() {
      styleDir = initPath;
      cssDir = initPath;
      privateTemplateButton = initPath;
    }
  }

  /** ローカライズに関するファイルおよびディレクトリのパスをまとめたクラス. */
  public static class Locales {
    /** 言語ファイル格納するディレクトリのパス. */
    public final Path dir;
    /** 言語ファイルの名前. */
    public final String fileName;

    /** コンストラクタ (デシリアライズ用). */
    private Locales() {
      dir = initPath;
      fileName = "";
    }
  }

  /**
   * {@code filePath} が指すマニフェストファイルを読み込み, {@link NodeManifest} を作成する.
   *
   * <p>マニフェストファイルに記述された各パスは, {@code filePath} の親ディレクトリを先頭に付けた
   * 絶対パスに変換して格納する.
   *
   * @param filePath マニフェストファイルのパス
   * @return 作成した {@link NodeManifest}
   * @throws IOException マニフェストファイルの読み込みに失敗した場合
   */
  public static NodeManifest create(Path filePath) throws IOException {
    Path basePath = filePath.toAbsolutePath().getParent();
    Gson gson = new GsonBuilder()
        .registerTypeAdapter(Path.class, new PathTypeAdapter(basePath))
        .create();
    try (var jr = gson.newJsonReader(new FileReader(filePath.toString()))) {
      return gson.fromJson(jr, NodeManifest.class);
    }
  }
}
