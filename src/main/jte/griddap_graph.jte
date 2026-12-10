@import com.cohort.util.Calendar2
@import gov.noaa.pfel.erddap.jte.GraphSettingsModel
@import gov.noaa.pfel.erddap.jte.GraphZoomButton
@import gov.noaa.pfel.erddap.jte.GriddapGraphAxisConstraint
@import gov.noaa.pfel.erddap.jte.GriddapGraphVarSelector
@import gov.noaa.pfel.erddap.jte.TemplateHelper
@import gov.noaa.pfel.erddap.jte.YouAreHere
@import gov.noaa.pfel.erddap.util.EDMessages.Message
@import jakarta.servlet.http.HttpServletRequest
@import java.util.List

@param YouAreHere youAreHere
@param int language = 0
@param String tErddapUrl = ""
@param String loggedInAs = ""
@param String endOfRequest = ""
@param HttpServletRequest request = null

@param String datasetID = ""
@param String datasetInfoHtml = ""
@param String formName = "f1"
@param List<String> draws = List.of()
@param int draw = 0
@param List<GriddapGraphVarSelector> varSelectors = List.of()
@param List<GriddapGraphAxisConstraint> axisConstraints = List.of()
@param GraphSettingsModel graphSettings = null
@param String makeQueryScript = ""
@param List<String> fileTypeOptions = List.of()
@param String defaultFileTypeOption = ".png"
@param String graphQuery = ""

@param boolean zoomLatLon = false
@param List<GraphZoomButton> zoomLatLonButtons = List.of()
@param boolean zoomTime = false
@param int idealTimeN = 1
@param int idealTimeUnits = 0
@param List<GraphZoomButton> zoomTimeButtons = List.of()
@param boolean zoomX = false
@param List<GraphZoomButton> zoomXButtons = List.of()

@param int imageWidth = 480
@param int imageHeight = 480
@param String sliderScriptHtml = ""
@param String dasContent = ""
@param String dapBase = ""
@param String exampleHref = ""
@param String exampleText = ""
@param String noHyperExample = ""
@param String dimNamesExample = ""
@param String longDapDescription = ""

@template.layout.main(
    tErddapUrl=tErddapUrl,
    language=language,
    youAreHere=youAreHere,
    endOfRequest=endOfRequest,
    loggedInAs=loggedInAs,
    request=request,
    content=@`
!{
    String dimTooltip = TemplateHelper.getMessage(Message.EDD_GRID_DIMENSION_TOOLTIP, language)
        + "<br>"
        + TemplateHelper.getMessage(Message.EDD_GRID_VAR_HAS_DIM_TOOLTIP, language);
    String startTooltip = TemplateHelper.getMessage(Message.EDD_GRID_DIMENSION_TOOLTIP, language)
        + "<br>"
        + TemplateHelper.getMessage(Message.EDD_GRID_START_STOP_TOOLTIP, language)
        + "<br>"
        + TemplateHelper.getMessage(Message.EDD_GRID_START_TOOLTIP, language);
    String stopTooltip = TemplateHelper.getMessage(Message.EDD_GRID_DIMENSION_TOOLTIP, language)
        + "<br>"
        + TemplateHelper.getMessage(Message.EDD_GRID_START_STOP_TOOLTIP, language)
        + "<br>"
        + TemplateHelper.getMessage(Message.EDD_GRID_STOP_TOOLTIP, language);
    String timeRangeTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.MAG_TIME_RANGE_TOOLTIP, language)
            + TemplateHelper.getMessage(Message.MAG_TIME_RANGE_TOOLTIP2, language));
    String idealTimeUnitsName =
        idealTimeUnits >= 0 && idealTimeUnits < Calendar2.IDEAL_UNITS_OPTIONS.size()
            ? Calendar2.IDEAL_UNITS_OPTIONS.get(idealTimeUnits)
            : "";
}
<script src="${tErddapUrl}/images/wz_dragdrop.js"></script>
<div class="standard_width">
  $unsafe{datasetInfoHtml}
  @template.components.noscript()

  &nbsp;
  <table class="compact">
    <tr>
      <td class="L T">
        <form action="" method="get" name="${formName}">
          <table class="compact nowrap">
            <tr>
              <td><strong>${TemplateHelper.getMessage(Message.MAG_GRAPH_TYPE, language)}:&nbsp;</strong></td>
              <td>
                <select name="draw" size="1"
                        onchange="mySubmit(${draw < 3 ? "f1.draw.selectedIndex<3" : "false"});">
                  @for(int i = 0; i < draws.size(); i++)
                    <option value="${draws.get(i)}" selected="${i == draw}">${draws.get(i)}</option>
                  @endfor
                </select>
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html="<div class=\"standard_max_width\">" + TemplateHelper.getMessage(Message.MAG_GRAPH_TYPE_TOOLTIP_GRID, language) + "</div>"
                )
              </td>
            </tr>
            @for(GriddapGraphVarSelector v : varSelectors)
              <tr>
                <td>${v.getLabel()}&nbsp;</td>
                <td>
                  <select name="var${v.getIndex()}" size="1" onchange="mySubmit(true);">
                    @for(int i = 0; i < v.getOptions().size(); i++)
                      <option value="${v.getOptions().get(i)}" selected="${i == v.getSelectedIndex()}">${v.getOptions().get(i)}</option>
                    @endfor
                  </select>
                  @template.components.tooltip_image(
                      request=request,
                      language=language,
                      loggedInAs=loggedInAs,
                      html=v.getHelpHtml()
                  )
                </td>
              </tr>
            @endfor
          </table>

          &nbsp;
          <table class="compact nowrap" style="width:50%;">
            <tr>
              <th class="L">
                ${TemplateHelper.getMessage(Message.EDD_GRID_DIMENSION_RANGES, language)}
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html=dimTooltip
                )
              </th>
              <th style="text-align:center;">
                &nbsp;&nbsp;&nbsp;&nbsp;${TemplateHelper.getMessage(Message.EDD_GRID_START, language)}
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html=startTooltip
                )
              </th>
              <th style="text-align:center;">
                &nbsp;&nbsp;&nbsp;&nbsp;${TemplateHelper.getMessage(Message.EDD_GRID_STOP, language)}
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html=stopTooltip
                )
              </th>
            </tr>
            @for(GriddapGraphAxisConstraint a : axisConstraints)
              <tr>
                <td>
                  ${a.getDisplayName()}
                  $unsafe{a.getTooltipImageHtml()}
                </td>
                <td>
                  @if(a.isShowStartAndStop())
                    <table class="compact nowrap" style="width:10%;">
                      <tr>
                        <td>
                          &nbsp;&nbsp;&nbsp;&nbsp;<input type="text" name="start${a.getIndex()}"
                                                         size="${a.getStartFieldSize()}" maxlength="255"
                                                         value="${a.getStartValue()}"
                                                         onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(a.getRangeTooltip())}')"
                                                         onmouseout="UnTip()">
                        </td>
                        $unsafe{a.getStartButtonsHtml()}
                      </tr>
                    </table>
                  @else
                    &nbsp;&nbsp;&nbsp;&nbsp;<span class="subduedColor">&nbsp;$unsafe{TemplateHelper.getMessage(Message.MAG_JUST_1_VALUE, language)}</span>
                    <input type="hidden" name="start${a.getIndex()}" value="SeeStop">
                  @endif
                </td>
                <td>
                  <table class="compact nowrap" style="width:10%;">
                    <tr>
                      <td>
                        &nbsp;&nbsp;&nbsp;&nbsp;<input type="text" name="stop${a.getIndex()}"
                                                       size="${a.getStopFieldSize()}" maxlength="255"
                                                       value="${a.getStopValue()}"
                                                       onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(a.getRangeTooltip())}')"
                                                       onmouseout="UnTip()">
                      </td>
                      $unsafe{a.getStopButtonsHtml()}
                    </tr>
                  </table>
                </td>
              </tr>
              <tr>
                <td colspan="3" class="N">
                  $unsafe{a.getSliderHtml()}
                </td>
              </tr>
            @endfor
          </table>

          @if(zoomTime)
            <input type="hidden" name="timeN" value="${idealTimeN}">
            <input type="hidden" name="timeUnits" value="${idealTimeUnitsName}">
          @endif

          @if(graphSettings != null)
            @template.components.graph_settings(
                settings=graphSettings,
                language=language,
                protocol="griddap"
            )
          @endif

          @if(makeQueryScript != null && !makeQueryScript.isEmpty())
            <script>
              $unsafe{makeQueryScript}
            </script>
          @endif

          @template.components.graph_download_actions(
              protocol="griddap",
              tErddapUrl=tErddapUrl,
              datasetID=datasetID,
              language=language,
              loggedInAs=loggedInAs,
              request=request,
              fileTypeOptions=fileTypeOptions,
              defaultFileTypeOption=defaultFileTypeOption,
              graphQuery=graphQuery
          )
        </form>
      </td>
      <td>&nbsp;&nbsp;&nbsp;&nbsp;</td>
      <td class="L T">
        @if(zoomLatLon)
          $unsafe{TemplateHelper.getMessage(Message.MAG_ZOOM_CENTER, language)}
          @template.components.tooltip_image(
              request=request,
              language=language,
              loggedInAs=loggedInAs,
              html=TemplateHelper.getMessage(Message.MAG_ZOOM_CENTER_TOOLTIP, language)
          )
          <br><strong>${TemplateHelper.getMessage(Message.MAG_ZOOM, language)}:</strong>
          @for(GraphZoomButton btn : zoomLatLonButtons)
            @if(btn.isDisabled())
              <input type="button" class="skinny" value="${btn.getLabel()}" disabled
                     onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                     onmouseout="UnTip()">
            @else
              <input type="button" class="skinny" value="${btn.getLabel()}"
                     onmouseup="${btn.getOnMouseUp()}"
                     onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                     onmouseout="UnTip()">
            @endif
          @endfor
          <br>
        @endif

        @if(zoomTime)
          <strong>${TemplateHelper.getMessage(Message.MAG_TIME_RANGE, language)}</strong>
          <select name="timeN" size="1"
                  onchange="f1.timeN.value=this.options[this.selectedIndex].text; mySubmit(true);"
                  onmouseover="Tip('$unsafe{timeRangeTip}')"
                  onmouseout="UnTip()">
            @for(int i = 0; i < Calendar2.IDEAL_N_OPTIONS.length; i++)
              <option value="${Calendar2.IDEAL_N_OPTIONS[i]}" selected="${i == idealTimeN - 1}">${Calendar2.IDEAL_N_OPTIONS[i]}</option>
            @endfor
          </select>
          <select name="timeUnits" size="1"
                  onchange="f1.timeUnits.value=this.options[this.selectedIndex].text; mySubmit(true);"
                  onmouseover="Tip('$unsafe{timeRangeTip}')"
                  onmouseout="UnTip()">
            @for(int i = 0; i < Calendar2.IDEAL_UNITS_OPTIONS.size(); i++)
              <option value="${Calendar2.IDEAL_UNITS_OPTIONS.get(i)}" selected="${i == idealTimeUnits}">${Calendar2.IDEAL_UNITS_OPTIONS.get(i)}</option>
            @endfor
          </select>
          @for(GraphZoomButton btn : zoomTimeButtons)
            @if(btn.isGap())
              @for(int s = 0; s < btn.getGapSpaces(); s++)&nbsp;@endfor
            @else
              &nbsp;<img src="${btn.getImageUrl()}" alt="${btn.getAlt()}" class="B"
                         onmouseup="${btn.getOnMouseUp()}"
                         onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                         onmouseout="UnTip()">
            @endif
          @endfor
          <br>
        @endif

        @if(zoomX)
          <strong>X range:</strong>&nbsp;
          @for(GraphZoomButton btn : zoomXButtons)
            @if(btn.isGap())
              @for(int s = 0; s < btn.getGapSpaces(); s++)&nbsp;@endfor
            @elseif(btn.isImage())
              <img src="${btn.getImageUrl()}" alt="${btn.getAlt()}" class="B"
                   onmouseup="${btn.getOnMouseUp()}"
                   onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                   onmouseout="UnTip()">&nbsp;
            @else
              <button type="button" name="${btn.getName()}"
                      onmouseup="${btn.getOnMouseUp()}"
                      onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                      onmouseout="UnTip()">${btn.getLabel()}</button>&nbsp;
            @endif
          @endfor
          <br>
        @endif

        @if(zoomLatLon)
          <a href="${tErddapUrl}/griddap/${datasetID}.graph?${graphQuery}&amp;.click="><img ismap width="${imageWidth}" height="${imageHeight}" alt="${TemplateHelper.getMessage(Message.PATIENT_YOUR_GRAPH, language)}" src="${tErddapUrl}/griddap/${datasetID}.png?${graphQuery}"></a>
        @else
          <img width="${imageWidth}" height="${imageHeight}" alt="${TemplateHelper.getMessage(Message.PATIENT_YOUR_GRAPH, language)}" src="${tErddapUrl}/griddap/${datasetID}.png?${graphQuery}">
        @endif
      </td>
    </tr>
  </table>

  @template.components.do_with_graphs(
      tErddapUrl=tErddapUrl,
      language=language
  )

  @template.components.das_section(
      language=language,
      dasContent=dasContent
  )

  @template.components.dap_instructions(
      protocol="griddap",
      language=language,
      tErddapUrl=tErddapUrl,
      dapBase=dapBase,
      exampleHref=exampleHref,
      exampleText=exampleText,
      noHyperExample=noHyperExample,
      dimNamesExample=dimNamesExample,
      longDapDescription=longDapDescription
  )

  @if(sliderScriptHtml != null && !sliderScriptHtml.isEmpty())
    $unsafe{sliderScriptHtml}
  @endif
</div>
`)
