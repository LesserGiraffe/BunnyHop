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

package net.seapanda.bunnyhop.node.model.event;

import java.util.Map;
import java.util.Objects;
import net.seapanda.bunnyhop.common.configuration.BhConstants;
import net.seapanda.bunnyhop.node.model.derivative.DerivativeBuilder;
import net.seapanda.bunnyhop.node.model.factory.BhNodeFactory;
import net.seapanda.bunnyhop.node.model.service.BhNodePlacer;
import net.seapanda.bunnyhop.service.LogManager;
import net.seapanda.bunnyhop.service.script.BhScriptRepository;
import net.seapanda.bunnyhop.utility.textdb.TextDatabase;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeObject;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;

/**
 * 外部スクリプトが共通で使うデータを提供するクラス.
 *
 * @author K.Koike
 */
public class CommonDataSupplier {

  /** 共通データを作るスクリプトのファイル名. */
  private final String scriptName;
  private final BhScriptRepository repository;
  private final BhNodeFactory factory;
  private final TextDatabase textDb;
  /** 外部スクリプトが共通で使う Javascript オブジェクト. */
  private volatile Object commonObj = null;

  /**
   * コンストラクタ.
   *
   * @param scriptName 共通データを作るスクリプトのファイル名
   * @param repository {@code scriptName} のスクリプトを取得するためのリポジトリ
   * @param factory 外部スクリプトに渡す {@link BhNodeFactory}
   * @param textDb 外部スクリプトに渡す {@link TextDatabase}
   */
  public CommonDataSupplier(
      String scriptName,
      BhScriptRepository repository,
      BhNodeFactory factory,
      TextDatabase textDb) {
    Objects.requireNonNull(scriptName);
    Objects.requireNonNull(repository);
    Objects.requireNonNull(factory);
    Objects.requireNonNull(textDb);
    this.scriptName = scriptName;
    this.repository = repository;
    this.factory = factory;
    this.textDb = textDb;
  }

  /** 外部スクリプトが共通で使うオブジェクトを返す. */
  public Object getCommonObj() {
    // BhNodeFactory がノードを作れるようになってから JavaScript オブジェクトを作りたいので遅延初期化する.
    if (commonObj != null) {
      return commonObj;
    }

    synchronized (this) {
      if (commonObj == null) {
        commonObj = createCommonJsObj();
      }
      return commonObj;
    }
  }

  /** 各スクリプトが共通で使う JavaScript オブジェクトを生成する. */
  private Object createCommonJsObj() {
    if (!repository.allExist(scriptName)) {
      return createEmptyJsObject();
    }

    try (Context cx = Context.enter()) {
      Object jsObj = repository.getScript(scriptName)
            .exec(cx, createScriptScope(cx), Undefined.SCRIPTABLE_UNDEFINED);
      return (jsObj instanceof NativeObject) ? jsObj : createEmptyJsObject();
    } catch (Exception e) {
      LogManager.logger().error(e, "Failed to execute %s", scriptName);
    }
    return createEmptyJsObject();
  }

  /** 空の JavaScript のオブジェクトを作る. */
  private Scriptable createEmptyJsObject() {
    try (Context cx = Context.enter()) {
      return cx.initStandardObjects();
    }
  }

  private ScriptableObject createScriptScope(Context cx) {
    ScriptableObject scope = cx.initStandardObjects();
    Map.of(
        BhConstants.JsIdName.BH_NODE_FACTORY, factory,
        BhConstants.JsIdName.BH_DERIVATIVE_BUILDER, new DerivativeBuilder(),
        BhConstants.JsIdName.BH_NODE_PLACER, new BhNodePlacer(),
        BhConstants.JsIdName.BH_TEXT_DB, textDb)
        .forEach((key, val) -> scope.put(key, scope, Context.javaToJS(val, scope)));
    return scope;
  }
}
