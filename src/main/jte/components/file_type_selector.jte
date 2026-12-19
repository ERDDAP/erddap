@import gov.noaa.pfel.erddap.jte.TemplateHelper
@import gov.noaa.pfel.erddap.util.EDMessages.Message
@import java.util.List

@param String tErddapUrl = ""
@param String protocol = "tabledap"
@param int language = 0
@param List<String> dataFileTypeDescriptions = List.of()
@param List<String> imageFileTypeDescriptions = List.of()
@param String defaultFileTypeOption = ".htmlTable"

!{
    String tooltip = TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.EDD_SELECT_FILE_TYPE, language));
}

<p><strong>${TemplateHelper.getMessage(Message.EDD_FILE_TYPE, language)}</strong>
 (<a rel="help" href="${tErddapUrl}/${protocol}/documentation.html#fileType">${TemplateHelper.getMessage(Message.MORE_INFORMATION, language)}</a>)</p>

<select name="fileType" size="1" onmouseover="Tip('${tooltip}')" onmouseout="UnTip()">
  @if(!dataFileTypeDescriptions.isEmpty())
    <optgroup label="${TemplateHelper.getMessage(Message.EDD_DATA_FILE_TYPES, language)}">
    @for(String desc : dataFileTypeDescriptions)
      <option value="${desc}" selected="${defaultFileTypeOption != null && desc.startsWith(defaultFileTypeOption + " ")}">${desc}</option>
    @endfor
    </optgroup>
  @endif
  @if(!imageFileTypeDescriptions.isEmpty())
    <optgroup label="${TemplateHelper.getMessage(Message.EDD_IMAGE_FILE_TYPES, language)}">
    @for(String desc : imageFileTypeDescriptions)
      <option value="${desc}" selected="${defaultFileTypeOption != null && desc.startsWith(defaultFileTypeOption + " ")}">${desc}</option>
    @endfor
    </optgroup>
  @endif
</select>

