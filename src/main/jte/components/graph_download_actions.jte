@import com.cohort.util.String2
@import gov.noaa.pfel.erddap.jte.TemplateHelper
@import gov.noaa.pfel.erddap.util.EDMessages.Message
@import jakarta.servlet.http.HttpServletRequest
@import java.util.List

@param String protocol = "griddap"
@param String tErddapUrl = ""
@param String datasetID = ""
@param int language = 0
@param String loggedInAs = ""
@param HttpServletRequest request = null
@param List<String> fileTypeOptions = List.of()
@param String defaultFileTypeOption = ".png"
@param String graphQuery = ""

!{
    String redrawTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.MAG_REDRAW_TOOLTIP, language));
    String fileTypeTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.EDD_SELECT_FILE_TYPE, language));
    String downloadTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.MAG_DOWNLOAD_TOOLTIP, language)
            + "<br>"
            + TemplateHelper.getMessage(Message.PATIENT_DATA, language));
    String genViewHtml = String2.replaceAll(
        "<div class=\"standard_max_width\">"
            + TemplateHelper.getMessage(Message.JUST_GENERATE_AND_VIEW_GRAPH_URL_TOOLTIP, language)
            + "</div>",
        "&protocolName;",
        protocol);
    String genViewTip = TemplateHelper.escapeTooltipForTip(genViewHtml);
    String baseDatasetUrl = tErddapUrl + "/" + protocol + "/" + datasetID;
}
&nbsp;
<table class="compact">
  <tr>
    <td>
      <button type="button"
              onmouseup="mySubmit(true);"
              onmouseover="Tip('$unsafe{redrawTip}')"
              onmouseout="UnTip()"><span style="font-size:large;"><strong>${TemplateHelper.getMessage(Message.MAG_REDRAW, language)}</strong></span></button>
      ${TemplateHelper.getMessage(Message.PATIENT_DATA, language)}
    </td>
  </tr>
  <tr>
    <td>
      &nbsp;<br>${TemplateHelper.getMessage(Message.OPTIONAL, language)}:<br>${TemplateHelper.getMessage(Message.MAG_FILE_TYPE, language)}:
      <select name="fType" size="1"
              onchange="document.f1.tUrl.value='${baseDatasetUrl}' + document.f1.fType.options[document.f1.fType.selectedIndex].text + '?${graphQuery}';"
              onmouseover="Tip('$unsafe{fileTypeTip}')"
              onmouseout="UnTip()">
        @for(String opt : fileTypeOptions)
          <option value="${opt}" selected="${opt.equals(defaultFileTypeOption)}">${opt}</option>
        @endfor
      </select>
      (<a rel="help" href="${tErddapUrl}/${protocol}/documentation.html#fileType">${TemplateHelper.getMessage(Message.EDD_FILE_TYPE_INFORMATION, language)}</a>)
      <br>and
      <input type="button"
             value="${TemplateHelper.getMessage(Message.MAG_DOWNLOAD, language)}"
             onmouseup="window.location='${baseDatasetUrl}' + document.f1.fType.options[document.f1.fType.selectedIndex].text + '?${graphQuery}';"
             onmouseover="Tip('$unsafe{downloadTip}')"
             onmouseout="UnTip()">
    </td>
  </tr>
  <tr>
    <td>
      ${TemplateHelper.getMessage(Message.MAG_VIEW_URL, language)}:
      <input type="text" name="tUrl" size="60" maxlength="1000"
             value="${baseDatasetUrl}${defaultFileTypeOption}?${graphQuery}"
             onmouseover="Tip('$unsafe{genViewTip}')"
             onmouseout="UnTip()">
      <br>(<a rel="help" href="${tErddapUrl}/${protocol}/documentation.html" title="${protocol} documentation">$unsafe{TemplateHelper.getMessage(Message.MAG_DOCUMENTATION, language)}</a>
      @template.components.tooltip_image(
          request=request,
          language=language,
          loggedInAs=loggedInAs,
          html=genViewHtml
      ))
    </td>
  </tr>
</table>
