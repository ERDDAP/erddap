@import com.cohort.util.Calendar2
@import gov.noaa.pfel.coastwatch.util.HtmlWidgets
@import gov.noaa.pfel.erddap.jte.GraphSettingsModel
@import gov.noaa.pfel.erddap.jte.GraphZoomButton
@import gov.noaa.pfel.erddap.jte.TabledapGraphConstraintRow
@import gov.noaa.pfel.erddap.jte.TabledapGraphVarSelector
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
@param String imageDirUrl = ""
@param String distinctOptionsScript = ""
@param List<String> draws = List.of()
@param int draw = 0
@param List<TabledapGraphVarSelector> varSelectors = List.of()
@param List<String> dvNames0 = List.of()
@param List<String> operators = List.of()
@param List<String> ppeOperators = List.of()
@param List<TabledapGraphConstraintRow> constraintRows = List.of()
@param String functionHtml = ""
@param GraphSettingsModel graphSettings = null
@param String makeQueryScript = ""
@param List<String> fileTypeOptions = List.of()
@param String defaultFileTypeOption = ".png"
@param String graphQuery = ""

@param boolean zoomLatLon = false
@param List<GraphZoomButton> zoomLatLonButtons = List.of()
@param boolean zoomX = false
@param List<GraphZoomButton> zoomXButtons = List.of()
@param boolean zoomTime = false
@param int idealTimeN = 1
@param int idealTimeUnits = 0
@param String timeNOnChange = ""
@param String timeUnitsOnChange = ""
@param List<GraphZoomButton> zoomTimeButtons = List.of()

@param int imageWidth = 480
@param int imageHeight = 480
@param String dasContent = ""
@param String dapBase = ""
@param String exampleHref = ""
@param String exampleText = ""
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
    String conVarTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.EDD_TABLE_OPT_CONSTRAINT_VAR, language));
    String opTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.EDD_TABLE_SELECT_AN_OPERATOR, language));
    String distinctSelectTip = TemplateHelper.escapeTooltipForTip(
        "<div class=\"narrow_max_width\">"
            + TemplateHelper.getMessage(Message.EDD_TABLE_SELECT_CONSTRAINT_TOOLTIP, language)
            + "</div>");
    String prevItemTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.MAG_ITEM_PREVIOUS, language));
    String nextItemTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.MAG_ITEM_NEXT, language));
    String timeRangeTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(Message.MAG_TIME_RANGE_TOOLTIP, language));
    String constraintHelpTooltip =
        "<div class=\"narrow_max_width\">"
            + TemplateHelper.getMessage(Message.EDD_TABLE_CONSTRAINT_TOOLTIP, language)
            + "</div>";
}
<div class="standard_width">
  $unsafe{datasetInfoHtml}
  @template.components.noscript()

  &nbsp;
  <table class="compact">
    <tr>
      <td class="T">
        <form action="" method="get" name="${formName}">
          @if(distinctOptionsScript != null && !distinctOptionsScript.isEmpty())
            <script>
              $unsafe{distinctOptionsScript}
            </script>
          @endif

          <table class="compact nowrap">
            <tr>
              <td><strong>${TemplateHelper.getMessage(Message.MAG_GRAPH_TYPE, language)}:&nbsp;</strong></td>
              <td>
                <select name="draw" size="1"
                        onchange="mySubmit(${draw < 3 ? "document.f1.draw.selectedIndex<3" : "false"});">
                  @for(int i = 0; i < draws.size(); i++)
                    <option value="${draws.get(i)}" selected="${i == draw}">${draws.get(i)}</option>
                  @endfor
                </select>
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html="<div class=\"standard_max_width\">" + TemplateHelper.getMessage(Message.MAG_GRAPH_TYPE_TOOLTIP_TABLE, language) + "</div>"
                )
              </td>
            </tr>
            @for(TabledapGraphVarSelector v : varSelectors)
              <tr>
                <td>${v.getLabel()}&nbsp;</td>
                <td>
                  @if(v.isShowPlusMinus() && v.getOptions().size() >= 2)
                    <table class="compact">
                      <tr>
                        <td>
                          <select name="var${v.getIndex()}" size="1"
                                  onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(v.getHelpHtml())}')"
                                  onmouseout="UnTip()">
                            @for(int i = 0; i < v.getOptions().size(); i++)
                              <option value="${v.getOptions().get(i)}" selected="${i == v.getSelectedIndex()}">${v.getOptions().get(i)}</option>
                            @endfor
                          </select>
                        </td>
                        <td class="B">
                          <img class="B" src="${imageDirUrl}minus.gif" alt="-"
                               onmouseover="Tip('Select the previous item.')"
                               onmouseout="UnTip()"
                               onmouseup="var sel=document.${formName}.var${v.getIndex()}; if (sel.selectedIndex>0) { sel.selectedIndex--; mySubmit(true); }">
                        </td>
                        <td class="B">
                          <img class="B" src="${imageDirUrl}plus.gif" alt="+"
                               onmouseover="Tip('Select the next item.')"
                               onmouseout="UnTip()"
                               onmouseup="var sel=document.${formName}.var${v.getIndex()}; if (sel.selectedIndex<sel.length-1) { sel.selectedIndex++; mySubmit(true); }">
                        </td>
                      </tr>
                    </table>
                  @else
                    <select name="var${v.getIndex()}" size="1"
                            onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(v.getHelpHtml())}')"
                            onmouseout="UnTip()">
                      @for(int i = 0; i < v.getOptions().size(); i++)
                        <option value="${v.getOptions().get(i)}" selected="${i == v.getSelectedIndex()}">${v.getOptions().get(i)}</option>
                      @endfor
                    </select>
                  @endif
                </td>
              </tr>
            @endfor
          </table>

          &nbsp;
          <table class="compact nowrap">
            <tr>
              <th>
                ${TemplateHelper.getMessage(Message.EDD_TABLE_CONSTRAINTS, language)}
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html=TemplateHelper.getMessage(Message.MAG_CONSTRAINT_HELP, language)
                )
              </th>
              <th style="text-align:center;" colspan="2">
                $unsafe{TemplateHelper.getMessage(Message.EDD_TABLE_OPT_CONSTRAINT1_HTML, language)}
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html=constraintHelpTooltip
                )
              </th>
              <th style="text-align:center;" colspan="2">
                $unsafe{TemplateHelper.getMessage(Message.EDD_TABLE_OPT_CONSTRAINT2_HTML, language)}
                @template.components.tooltip_image(
                    request=request,
                    language=language,
                    loggedInAs=loggedInAs,
                    html=constraintHelpTooltip
                )
              </th>
            </tr>
            @for(TabledapGraphConstraintRow row : constraintRows)
              <tr>
                <td>
                  @if(!row.getVarOnChangeJs().isEmpty())
                    <select name="cVar${row.getRowIndex()}" size="1"
                            onchange="${row.getVarOnChangeJs()}"
                            onmouseover="Tip('$unsafe{conVarTip}')"
                            onmouseout="UnTip()">
                      @for(int i = 0; i < dvNames0.size(); i++)
                        <option value="${dvNames0.get(i)}" selected="${i == row.getSelectedVarIndex()}">${dvNames0.get(i)}</option>
                      @endfor
                    </select>
                  @else
                    <select name="cVar${row.getRowIndex()}" size="1"
                            onmouseover="Tip('$unsafe{conVarTip}')"
                            onmouseout="UnTip()">
                      @for(int i = 0; i < dvNames0.size(); i++)
                        <option value="${dvNames0.get(i)}" selected="${i == row.getSelectedVarIndex()}">${dvNames0.get(i)}</option>
                      @endfor
                    </select>
                  @endif
                </td>
                <td class="R">
                  &nbsp;&nbsp;&nbsp;<select name="cOp${row.getRowIndex()}a" size="1"
                                            onmouseover="Tip('$unsafe{opTip}')"
                                            onmouseout="UnTip()">
                    @for(int i = 0; i < operators.size(); i++)
                      <option value="${ppeOperators.get(i)}" selected="${i == row.getOpAIndex()}">${operators.get(i)}</option>
                    @endfor
                  </select>
                </td>
                <td>
                  <input type="text" name="cVal${row.getRowIndex()}a" size="19" maxlength="255"
                         value="${row.getValA()}"
                         onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(row.getTooltipA())}')"
                         onmouseout="UnTip()">
                </td>
                <td class="R">
                  &nbsp;&nbsp;&nbsp;<select name="cOp${row.getRowIndex()}b" size="1"
                                            onmouseover="Tip('$unsafe{opTip}')"
                                            onmouseout="UnTip()">
                    @for(int i = 0; i < operators.size(); i++)
                      <option value="${ppeOperators.get(i)}" selected="${i == row.getOpBIndex()}">${operators.get(i)}</option>
                    @endfor
                  </select>
                </td>
                <td>
                  <input type="text" name="cVal${row.getRowIndex()}b" size="19" maxlength="255"
                         value="${row.getValB()}"
                         onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(row.getTooltipB())}')"
                         onmouseout="UnTip()">
                </td>
              </tr>
              @if(row.isHasDistinctOptions())
                <tr id="disRow${row.getRowIndex()}" style="${row.isDistinctVisible() ? "" : "display:none;"}">
                  <td>&nbsp;</td>
                  <td>&nbsp;</td>
                  <td colspan="3">
                    <table class="compact">
                      <tr>
                        <td>
                          <select name="dis${row.getRowIndex()}" id="dis${row.getRowIndex()}" size="1"
                                  onchange="document.${formName}.cVal${row.getRowIndex()}a.value=this.options[this.selectedIndex].text;"
                                  onmouseover="Tip('$unsafe{distinctSelectTip}')"
                                  onmouseout="UnTip()">
                            @for(int i = 0; i < row.getDistinctOptions().size(); i++)
                              <option value="${row.getDistinctOptions().get(i)}" selected="${i == row.getSelectedDistinctIndex()}">${row.getDistinctOptions().get(i)}</option>
                            @endfor
                          </select>
                        </td>
                        <td class="B">
                          <img class="B" src="${imageDirUrl}minus.gif" alt="-"
                               onmouseover="Tip('$unsafe{prevItemTip}')"
                               onmouseout="UnTip()"
                               onmouseup="var sel=document.${formName}.dis${row.getRowIndex()}; if (sel.selectedIndex>1) { document.${formName}.cVal${row.getRowIndex()}a.value=sel.options[--sel.selectedIndex].text; mySubmit(true); }">
                        </td>
                        <td class="B">
                          <img class="B" src="${imageDirUrl}plus.gif" alt="+"
                               onmouseover="Tip('$unsafe{nextItemTip}')"
                               onmouseout="UnTip()"
                               onmouseup="var sel=document.${formName}.dis${row.getRowIndex()}; if (sel.selectedIndex<sel.length-1) { document.${formName}.cVal${row.getRowIndex()}a.value=sel.options[++sel.selectedIndex].text; mySubmit(true); }">
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              @endif
            @endfor
          </table>

          @if(functionHtml != null && !functionHtml.isEmpty())
            $unsafe{functionHtml}
          @endif

          @if(graphSettings != null)
            @template.components.graph_settings(
                settings=graphSettings,
                language=language,
                protocol="tabledap"
            )
          @endif

          @if(makeQueryScript != null && !makeQueryScript.isEmpty())
            $unsafe{HtmlWidgets.PERCENT_ENCODE_JS}
            <script>
              $unsafe{makeQueryScript}
            </script>
          @endif

          @template.components.graph_download_actions(
              protocol="tabledap",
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
      <td>&nbsp;&nbsp;&nbsp;</td>
      <td class="L T">
        @if(zoomLatLon)
          $unsafe{TemplateHelper.getMessage(Message.MAG_ZOOM_CENTER, language)}
          @template.components.tooltip_image(
              request=request,
              language=language,
              loggedInAs=loggedInAs,
              html=TemplateHelper.getMessage(Message.MAG_ZOOM_CENTER_TOOLTIP, language)
          )
          <br><strong>${TemplateHelper.getMessage(Message.MAG_ZOOM, language)}:&nbsp;</strong>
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

        @if(zoomX || zoomTime)
          <table class="compact">
            @if(zoomX)
              <tr>
                <td><strong>X range:</strong>&nbsp;</td>
                <td>
                  @for(int i = 0; i < Math.min(2, zoomXButtons.size()); i++)
                    !{GraphZoomButton btn = zoomXButtons.get(i);}
                    @if(btn.isGap())
                      @for(int s = 0; s < btn.getGapSpaces(); s++)&nbsp;@endfor
                    @else
                      <button type="button" name="${btn.getName()}"
                              onmouseup="${btn.getOnMouseUp()}"
                              onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                              onmouseout="UnTip()">${btn.getLabel()}</button>&nbsp;
                    @endif
                  @endfor
                </td>
                @for(int i = 2; i < zoomXButtons.size(); i++)
                  !{GraphZoomButton btn = zoomXButtons.get(i);}
                  <td>
                    @if(btn.isGap())
                      @for(int s = 0; s < btn.getGapSpaces(); s++)&nbsp;@endfor
                    @elseif(btn.isImage())
                      <img src="${btn.getImageUrl()}" alt="${btn.getAlt()}" class="B"
                           onmouseup="${btn.getOnMouseUp()}"
                           onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                           onmouseout="UnTip()">&nbsp;
                    @endif
                  </td>
                @endfor
              </tr>
            @endif
            @if(zoomTime)
              <tr>
                <td><strong>${TemplateHelper.getMessage(Message.MAG_TIME_RANGE, language)}</strong>&nbsp;</td>
                <td>
                  <select name="timeN" size="1"
                          onchange="${timeNOnChange}"
                          onmouseover="Tip('$unsafe{timeRangeTip}')"
                          onmouseout="UnTip()">
                    @for(int i = 0; i < Calendar2.IDEAL_N_OPTIONS.length; i++)
                      <option value="${Calendar2.IDEAL_N_OPTIONS[i]}" selected="${i == idealTimeN - 1}">${Calendar2.IDEAL_N_OPTIONS[i]}</option>
                    @endfor
                  </select>
                  <select name="timeUnits" size="1"
                          onchange="${timeUnitsOnChange}"
                          onmouseover="Tip('$unsafe{timeRangeTip}')"
                          onmouseout="UnTip()">
                    @for(int i = 0; i < Calendar2.IDEAL_UNITS_OPTIONS.size(); i++)
                      <option value="${Calendar2.IDEAL_UNITS_OPTIONS.get(i)}" selected="${i == idealTimeUnits}">${Calendar2.IDEAL_UNITS_OPTIONS.get(i)}</option>
                    @endfor
                  </select>&nbsp;
                </td>
                @for(GraphZoomButton btn : zoomTimeButtons)
                  <td>
                    @if(btn.isGap())
                      @for(int s = 0; s < btn.getGapSpaces(); s++)&nbsp;@endfor
                    @else
                      <img src="${btn.getImageUrl()}" alt="${btn.getAlt()}" class="B"
                           onmouseup="${btn.getOnMouseUp()}"
                           onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(btn.getTooltip())}')"
                           onmouseout="UnTip()">&nbsp;
                    @endif
                  </td>
                @endfor
              </tr>
            @endif
          </table>
        @endif

        @if(zoomLatLon)
          <a href="${tErddapUrl}/tabledap/${datasetID}.graph?${graphQuery}&amp;.click="><img ismap width="${imageWidth}" height="${imageHeight}" alt="${TemplateHelper.getMessage(Message.PATIENT_YOUR_GRAPH, language)}" src="${tErddapUrl}/tabledap/${datasetID}.png?${graphQuery}"></a>
        @else
          <img width="${imageWidth}" height="${imageHeight}" alt="${TemplateHelper.getMessage(Message.PATIENT_YOUR_GRAPH, language)}" src="${tErddapUrl}/tabledap/${datasetID}.png?${graphQuery}">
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
      protocol="tabledap",
      language=language,
      tErddapUrl=tErddapUrl,
      dapBase=dapBase,
      exampleHref=exampleHref,
      exampleText=exampleText,
      longDapDescription=longDapDescription
  )
</div>
`)
