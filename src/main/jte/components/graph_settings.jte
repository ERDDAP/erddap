@import gov.noaa.pfel.coastwatch.sgt.GraphDataLayer
@import gov.noaa.pfel.coastwatch.sgt.SgtMap
@import gov.noaa.pfel.coastwatch.util.HtmlWidgets
@import gov.noaa.pfel.erddap.jte.GraphSettingsModel
@import gov.noaa.pfel.erddap.jte.TemplateHelper
@import gov.noaa.pfel.erddap.util.EDMessages.Message
@import gov.noaa.pfel.erddap.util.EDStatic
@import gov.noaa.pfel.erddap.variable.EDV

@param GraphSettingsModel settings
@param int language = 0
@param String protocol = "griddap"

!{
    String yMinTip = TemplateHelper.escapeTooltipForTip(
        "<div class=\"narrow_max_width\">"
            + TemplateHelper.getMessage(Message.MAG_GS_Y_RANGE_MIN_TOOLTIP, language)
            + TemplateHelper.getMessage(Message.MAG_GS_Y_RANGE_TOOLTIP, language)
            + "</div>");
    String yMaxTip = TemplateHelper.escapeTooltipForTip(
        "<div class=\"narrow_max_width\">"
            + TemplateHelper.getMessage(Message.MAG_GS_Y_RANGE_MAX_TOOLTIP, language)
            + TemplateHelper.getMessage(Message.MAG_GS_Y_RANGE_TOOLTIP, language)
            + "</div>");
    String landTip = TemplateHelper.escapeTooltipForTip(
        TemplateHelper.getMessage(
            "tabledap".equals(protocol)
                ? Message.MAG_GS_LAND_MASK_TOOLTIP_TABLE
                : Message.MAG_GS_LAND_MASK_TOOLTIP_GRID,
            language));
}
&nbsp;
<table class="compact nowrap">
  <tr>
    <th class="L" colspan="6">${TemplateHelper.getMessage(Message.MAG_GS, language)}</th>
  </tr>
  @if(settings.isShowMarker())
  <tr>
    <td>${TemplateHelper.getMessage(Message.MAG_GS_MARKER_TYPE, language)}:&nbsp;</td>
    <td>
      <select name="mType" size="1">
        @for(int i = 0; i < GraphDataLayer.MARKER_TYPES.size(); i++)
          <option value="${GraphDataLayer.MARKER_TYPES.get(i)}" selected="${i == settings.getMarkerTypeIndex()}">${GraphDataLayer.MARKER_TYPES.get(i)}</option>
        @endfor
      </select>
    </td>
    <td>&nbsp;${TemplateHelper.getMessage(Message.MAG_GS_SIZE, language)}:&nbsp;</td>
    <td>
      <select name="mSize" size="1">
        @for(int i = 0; i < GraphSettingsModel.MARKER_SIZES.size(); i++)
          <option value="${GraphSettingsModel.MARKER_SIZES.get(i)}" selected="${i == settings.getMarkerSizeIndex()}">${GraphSettingsModel.MARKER_SIZES.get(i)}</option>
        @endfor
      </select>
    </td>
    <td></td>
    <td></td>
  </tr>
  @endif
  @if(settings.isShowColor())
  <tr>
    <td>${TemplateHelper.getMessage(Message.MAG_GS_COLOR, language)}:&nbsp;</td>
    <td colspan="5">
      <table class="compact">
        <tr>
          @for(int i = 0; i < HtmlWidgets.PALETTE17.size(); i++)
            <td style="padding-top:3px; background-color:#${HtmlWidgets.PALETTE17.get(i)}">
              <input type="radio" name="colr" value="${HtmlWidgets.PALETTE17.get(i)}" checked="${i == settings.getColorIndex()}">
            </td>
          @endfor
        </tr>
      </table>
    </td>
  </tr>
  @endif
  @if(settings.isShowColorBar())
  <tr>
    <td>${TemplateHelper.getMessage(Message.MAG_GS_COLOR_BAR, language)}:&nbsp;</td>
    <td>
      <select name="p" size="1"
              onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_COLOR_BAR_TOOLTIP, language))}')"
              onmouseout="UnTip()">
        @for(int i = 0; i < EDStatic.messages.palettes0.length; i++)
          <option value="${EDStatic.messages.palettes0[i]}" selected="${i == settings.getPaletteIndex()}">${EDStatic.messages.palettes0[i]}</option>
        @endfor
      </select>
    </td>
    <td>&nbsp;${TemplateHelper.getMessage(Message.MAG_GS_CONTINUITY, language)}:&nbsp;</td>
    <td>
      <select name="pc" size="1"
              onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_CONTINUITY_TOOLTIP, language))}')"
              onmouseout="UnTip()">
        @for(int i = 0; i < GraphSettingsModel.CONTINUITY_OPTIONS.size(); i++)
          <option value="${GraphSettingsModel.CONTINUITY_OPTIONS.get(i)}" selected="${i == settings.getContinuousIndex()}">${GraphSettingsModel.CONTINUITY_OPTIONS.get(i)}</option>
        @endfor
      </select>
    </td>
    <td>&nbsp;${TemplateHelper.getMessage(Message.MAG_GS_SCALE, language)}:&nbsp;</td>
    <td>
      <select name="ps" size="1"
              onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_SCALE_TOOLTIP, language))}')"
              onmouseout="UnTip()">
        @for(int i = 0; i < EDV.VALID_SCALES0.size(); i++)
          <option value="${EDV.VALID_SCALES0.get(i)}" selected="${i == settings.getScaleIndex()}">${EDV.VALID_SCALES0.get(i)}</option>
        @endfor
      </select>
    </td>
  </tr>
  <tr>
    <td>&nbsp;&nbsp;&nbsp;&nbsp;${TemplateHelper.getMessage(Message.MAG_GS_MIN, language)}:&nbsp;</td>
    <td>
      <input type="text" name="pMin" size="10" maxlength="60" value="${settings.getPalMin()}"
             onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_MIN_TOOLTIP, language))}')"
             onmouseout="UnTip()">
    </td>
    <td>&nbsp;${TemplateHelper.getMessage(Message.MAG_GS_MAX, language)}:&nbsp;</td>
    <td>
      <input type="text" name="pMax" size="10" maxlength="60" value="${settings.getPalMax()}"
             onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_MAX_TOOLTIP, language))}')"
             onmouseout="UnTip()">
    </td>
    <td>&nbsp;${TemplateHelper.getMessage(Message.MAG_GS_N_SECTIONS, language)}:&nbsp;</td>
    <td>
      <select name="pSec" size="1"
              onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_N_SECTIONS_TOOLTIP, language))}')"
              onmouseout="UnTip()">
        @for(int i = 0; i < EDStatic.paletteSections.size(); i++)
          <option value="${EDStatic.paletteSections.get(i)}" selected="${i == settings.getPSectionsIndex()}">${EDStatic.paletteSections.get(i)}</option>
        @endfor
      </select>
    </td>
  </tr>
  @endif
  @if(settings.isShowVectorStandard())
  <tr>
    <td>${TemplateHelper.getMessage(Message.MAG_GS_VECTOR_STANDARD, language)}:&nbsp;</td>
    <td>
      <input type="text" name="vec" size="10" maxlength="30" value="${settings.getVectorStandard()}"
             onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_VECTOR_STANDARD_TOOLTIP, language))}')"
             onmouseout="UnTip()">
    </td>
    <td></td>
    <td></td>
    <td></td>
    <td></td>
  </tr>
  @endif
  @if(settings.isShowLandMask())
  <tr>
    <td>${TemplateHelper.getMessage(Message.MAG_GS_LAND_MASK, language)}:&nbsp;</td>
    <td>
      <select name="land" size="1"
              onmouseover="Tip('$unsafe{landTip}')"
              onmouseout="UnTip()">
        @for(int i = 0; i < SgtMap.drawLandMask_OPTIONS.size(); i++)
          <option value="${SgtMap.drawLandMask_OPTIONS.get(i)}" selected="${i == settings.getLandMaskIndex()}">${SgtMap.drawLandMask_OPTIONS.get(i)}</option>
        @endfor
      </select>
    </td>
    <td></td>
    <td></td>
    <td></td>
    <td></td>
  </tr>
  @endif
  <tr>
    <td>${TemplateHelper.getMessage(Message.MAG_GS_Y_AXIS_MIN, language)}:&nbsp;</td>
    <td>
      <input type="text" name="yRangeMin" size="10" maxlength="30" value="${settings.getYRangeMin()}"
             onmouseover="Tip('$unsafe{yMinTip}')"
             onmouseout="UnTip()">
    </td>
    <td>&nbsp;${TemplateHelper.getMessage(Message.MAG_GS_Y_AXIS_MAX, language)}:&nbsp;</td>
    <td>
      <input type="text" name="yRangeMax" size="10" maxlength="30" value="${settings.getYRangeMax()}"
             onmouseover="Tip('$unsafe{yMaxTip}')"
             onmouseout="UnTip()">
    </td>
    <td>
      &nbsp;<select name="yRangeAscending" size="1"
                    onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_Y_ASCENDING_TOOLTIP, language))}')"
                    onmouseout="UnTip()">
        @for(int i = 0; i < GraphSettingsModel.Y_ASCENDING_OPTIONS.size(); i++)
          <option value="${GraphSettingsModel.Y_ASCENDING_OPTIONS.get(i)}" selected="${(settings.isYAscending() && i == 0) || (!settings.isYAscending() && i == 1)}">${GraphSettingsModel.Y_ASCENDING_OPTIONS.get(i)}</option>
        @endfor
      </select>
    </td>
    <td>
      <select name="yScale" size="1"
              onmouseover="Tip('$unsafe{TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.MAG_GS_Y_SCALE_TOOLTIP, language))}')"
              onmouseout="UnTip()">
        @for(int i = 0; i < GraphSettingsModel.Y_SCALE_OPTIONS.size(); i++)
          <option value="${GraphSettingsModel.Y_SCALE_OPTIONS.get(i)}" selected="${i == settings.getYAxisScaleIndex()}">${GraphSettingsModel.Y_SCALE_OPTIONS.get(i)}</option>
        @endfor
      </select>
    </td>
  </tr>
</table>
