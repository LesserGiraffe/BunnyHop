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
 * マニフェストファイルに記述された, アプリケーションが使用する各種ファイルおよびディレクトリの絶対パスを格納するクラス.
 *
 * @author K.Koike
 */
public class AppManifest {

  private static final Path initPath = Path.of("");

  /** ライセンスファイルを格納したディレクトリのパス. */
  public final Path licenseDir;
  /** ノードの定義に関するファイルおよびディレクトリのパスを記したファイルのパス. */
  public final Path nodeManifest;
  /** コンパイラの設定ファイルのパス. */
  public final Path compilerConfig;
  /** シミュレータに関するファイルが格納されたディレクトリのパス. */
  public final Path simulatorRootDir;
  /** ビューに関するファイルおよびディレクトリのパスをまとめたオブジェクト. */
  public final View view;
  /** ランタイムに関するファイルのパスをまとめたオブジェクト. */
  public final Runtime runtime;
  /** ユーザ向けの設定に関するファイルのパスをまとめたオブジェクト. */
  public final Settings settings;
  /** ローカライズに関するファイルおよびディレクトリのパスをまとめたオブジェクト. */
  public final Locales locales;
  /** ログに関するファイルおよびディレクトリのパスをまとめたオブジェクト. */
  public final Log log;

  /** コンストラクタ (デシリアライズ用). */
  private AppManifest() {
    licenseDir = initPath;
    nodeManifest = initPath;
    compilerConfig = initPath;
    simulatorRootDir = initPath;
    view = new View();
    runtime = new Runtime();
    settings = new Settings();
    locales = new Locales();
    log = new Log();
  }

  /** ビューに関するファイルおよびディレクトリのパスをまとめたクラス. */
  public static class View {
    /** アプリケーションのアイコンファイルのパス. */
    public final Path appIcon;
    /** アプリケーションの CSS ファイルを格納したディレクトリのパス. */
    public final Path cssDir;
    /** アプリケーションの基底 UI 要素を定義した FXML ファイルのパス. */
    public final Path foundation;
    /** ワークスペースビューを定義した FXML ファイルのパス. */
    public final Path workspace;
    /** ノードシフタを定義した FXML ファイルのパス. */
    public final Path nodeShifter;
    /** ノード選択ビューを定義した FXML ファイルのパス. */
    public final Path nodeSelection;
    /** コールスタックビューを定義した FXML ファイルのパス. */
    public final Path callStack;
    /** 変数検査ビューを定義した FXML ファイルのパス. */
    public final Path variableInspection;
    /**  デバッグビューを定義した FXML ファイルのパス. */
    public final Path debugWindow;
    /** コンフィギュレータのビューを定義した FXML ファイルのパス. */
    public final Path configurator;
    /** コンフィギュレータの外観を決める CSS ファイルのパス. */
    public final Path configuratorCss;

    /** コンストラクタ (デシリアライズ用). */
    private View() {
      appIcon = initPath;
      cssDir = initPath;
      foundation = initPath;
      workspace = initPath;
      nodeShifter = initPath;
      nodeSelection = initPath;
      callStack = initPath;
      variableInspection = initPath;
      debugWindow = initPath;
      configurator = initPath;
      configuratorCss = initPath;
    }
  }

  /** ランタイムに関するファイルのパスをまとめたクラス. */
  public static class Runtime {

    /** ランタイムの起動・終了スクリプトに関するパスをまとめたオブジェクト. */
    public final Launch launch;

    /** コンストラクタ (デシリアライズ用). */
    private Runtime() {
      launch = new Launch();
    }

    /** ランタイムの起動・終了スクリプトに関するパスをまとめたクラス. */
    public static class Launch {
      /** ランタイムの起動と終了時に実行するスクリプトを格納したディレクトリのパス. */
      public final Path scriptDir;
      /** リモートでランタイムを起動するコマンドを作成するスクリプトのパス. */
      public final Path remoteStart;
      /** リモートでランタイムを終了するコマンドを作成するスクリプトのパス. */
      public final Path remoteEnd;
      /** リモートのランタイムの TCP ポートを取得するコマンドを作成するスクリプトのパス. */
      public final Path remoteGetPort;
      /** リモートの BhProgram のコピー先を作成するスクリプトのパス. */
      public final Path remoteGetDestPath;
      /** ローカルでランタイムを起動するコマンドを作成するスクリプトのパス. */
      public final Path localStart;

      /** コンストラクタ (デシリアライズ用). */
      private Launch() {
        scriptDir = initPath;
        remoteStart = initPath;
        remoteEnd = initPath;
        remoteGetPort = initPath;
        remoteGetDestPath = initPath;
        localStart = initPath;
      }
    }
  }

  /** ユーザ向けの設定に関するファイルのパスをまとめたクラス. */
  public static class Settings {
    /** アプリケーションの設定を格納したファイルのパス. */
    public final Path app;
    /** シミュレータの設定を格納したファイルのパス. */
    public final Path simulator;

    /** コンストラクタ (デシリアライズ用). */
    private Settings() {
      app = initPath;
      simulator = initPath;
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

  /** ログに関するファイルおよびディレクトリのパスをまとめたクラス. */
  public static class Log {
    /** ログファイルを格納するディレクトリのパス. */
    public final Path dir;
    /** ログファイルの頭につく文字列. */
    public final String filePrefix;

    /** コンストラクタ (デシリアライズ用). */
    private Log() {
      dir = initPath;
      filePrefix = "";
    }
  }

  /**
   * {@code manifestFilePath} が指すマニフェストファイルを読み込み, {@link AppManifest} を作成する.
   *
   * <p>マニフェストファイルに記述された各パスは, {@code filePath} の親ディレクトリを先頭に付けた
   * 絶対パスに変換して格納する.
   *
   * @param filePath マニフェストファイルのパス
   * @return 作成した {@link AppManifest}
   * @throws IOException マニフェストファイルの読み込みに失敗した場合
   */
  public static AppManifest create(Path filePath) throws IOException {
    Path basePath = filePath.toAbsolutePath().getParent();
    Gson gson = new GsonBuilder()
        .registerTypeAdapter(Path.class, new PathTypeAdapter(basePath))
        .create();
    try (var jr = gson.newJsonReader(new FileReader(filePath.toString()))) {
      return gson.fromJson(jr, AppManifest.class);
    }
  }
}
