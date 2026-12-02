package kitamura.docuware.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The {@code Document} part of an upload, i.e. the index values the new document is stored with.
 * This is the JSON DocuWare documents as {@code Index.json}.
 */
public class IndexData implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("Fields")
  private List<IndexField> fields = new ArrayList<>();

  public IndexData() {}

  public IndexData(List<IndexField> fields) {
    this.fields = fields == null ? new ArrayList<>() : new ArrayList<>(fields);
  }

  public static IndexData of(IndexField... fields) {
    return new IndexData(Arrays.asList(fields));
  }

  public IndexData add(IndexField field) {
    if (field != null) {
      fields.add(field);
    }
    return this;
  }

  public List<IndexField> getFields() {
    return fields;
  }

  public void setFields(List<IndexField> fields) {
    this.fields = fields == null ? new ArrayList<>() : fields;
  }
}
