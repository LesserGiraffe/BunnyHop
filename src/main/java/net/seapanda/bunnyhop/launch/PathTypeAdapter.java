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

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.nio.file.Path;

/**
 * JSON 中のパス文字列を {@link Path} として読み込む {@link TypeAdapter}.
 *
 * <p>読み込んだパス文字列の先頭に {@code basePath} を付けた絶対パスに変換する.
 *
 * @author K.Koike
 */
class PathTypeAdapter extends TypeAdapter<Path> {

  private final Path basePath;

  /**
   * コンストラクタ.
   *
   * @param basePath 読み込んだパス文字列の先頭に付ける基準パス
   */
  PathTypeAdapter(Path basePath) {
    this.basePath = basePath;
  }

  @Override
  public void write(JsonWriter out, Path value) throws IOException {
    throw new UnsupportedOperationException("Writing a Path value is not supported.");
  }

  @Override
  public Path read(JsonReader in) throws IOException {
    if (in.peek() == JsonToken.NULL) {
      in.nextNull();
      return null;
    }
    return basePath.resolve(in.nextString()).normalize().toAbsolutePath();
  }
}
