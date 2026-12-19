@import gov.noaa.pfel.erddap.jte.YouAreHere
@import gov.noaa.pfel.erddap.jte.TemplateHelper
@import gov.noaa.pfel.erddap.jte.GriddapAxisVariable
@import gov.noaa.pfel.erddap.jte.GriddapDataVariable
@import gov.noaa.pfel.erddap.util.EDMessages.Message
@import jakarta.servlet.http.HttpServletRequest
@import java.util.List

@param YouAreHere youAreHere
@param int language
@param String tErddapUrl
@param String loggedInAs = ""
@param String endOfRequest = ""
@param HttpServletRequest request = null

@param String datasetInfoHtml = ""
@param String formName = "form1"
@param List<GriddapAxisVariable> axisVariables = List.of()
@param List<GriddapDataVariable> dataVariables = List.of()
@param String checkAllJs = ""
@param String uncheckAllJs = ""
@param List<String> dataFileTypeDescriptions = List.of()
@param List<String> imageFileTypeDescriptions = List.of()
@param String defaultFileTypeOption = ".htmlTable"
@param String javaScript = ""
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
    String dimHelp = TemplateHelper.getMessage(Message.EDD_GRID_DIMENSION_TOOLTIP, language) + "\n<br>";
    String sss = dimHelp + TemplateHelper.getMessage(Message.EDD_GRID_SSS_TOOLTIP, language) + "\n<br>";
    String startTooltip = sss + TemplateHelper.getMessage(Message.EDD_GRID_START_TOOLTIP, language);
    String stopTooltip = sss + TemplateHelper.getMessage(Message.EDD_GRID_STOP_TOOLTIP, language);
    String strideTooltip = sss + TemplateHelper.getMessage(Message.EDD_GRID_STRIDE_TOOLTIP, language);
    String escapedDownloadTip = TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.EDD_GRID_DOWNLOAD_TOOLTIP, language));
}
<script src="${tErddapUrl}/images/wz_dragdrop.js"></script>
<div class="standard_width">
    $unsafe{datasetInfoHtml}

    &nbsp;
    @template.components.noscript()

    <form action="" method="get" name="${formName}">
        <table class="compact nowrap">
            <tr>
                <th class="L">
                    ${TemplateHelper.getMessage(Message.EDD_GRID_DIMENSION, language)}
                    @template.components.tooltip_image(
                        request=request,
                        language=language,
                        loggedInAs=loggedInAs,
                        html=dimHelp + TemplateHelper.getMessage(Message.EDD_GRID_VAR_HAS_DIM_TOOLTIP, language)
                    )
                </th>
                <th class="L">
                    ${TemplateHelper.getMessage(Message.EDD_GRID_START, language)}
                    @template.components.tooltip_image(
                        request=request,
                        language=language,
                        loggedInAs=loggedInAs,
                        html=startTooltip
                    )
                </th>
                <th class="L">
                    ${TemplateHelper.getMessage(Message.EDD_GRID_STRIDE, language)}
                    @template.components.tooltip_image(
                        request=request,
                        language=language,
                        loggedInAs=loggedInAs,
                        html=strideTooltip
                    )
                </th>
                <th class="L">
                    ${TemplateHelper.getMessage(Message.EDD_GRID_STOP, language)}
                    @template.components.tooltip_image(
                        request=request,
                        language=language,
                        loggedInAs=loggedInAs,
                        html=stopTooltip
                    )
                </th>
                <th class="L">
                    &nbsp;${TemplateHelper.getMessage(Message.EDD_GRID_N_VALUES, language)}
                    @template.components.tooltip_image(
                        request=request,
                        language=language,
                        loggedInAs=loggedInAs,
                        html=TemplateHelper.getMessage(Message.EDD_GRID_N_VALUES_HTML, language)
                    )
                </th>
                <th class="L">
                    &nbsp;&nbsp;&nbsp;${TemplateHelper.getMessage(Message.EDD_GRID_SPACING, language)}
                    @template.components.tooltip_image(
                        request=request,
                        language=language,
                        loggedInAs=loggedInAs,
                        html="<div class=\"narrow_max_width\">" + TemplateHelper.getMessage(Message.EDD_GRID_SPACING_TOOLTIP, language) + "</div>"
                    )
                </th>
            </tr>
            @for(GriddapAxisVariable a : axisVariables)
                <tr>
                    <td>
                        <input type="checkbox" name="avar${a.getIndex()}" id="avar${a.getIndex()}" value="${a.getName()}"
                               checked="${a.isChecked()}"
                               onmouseover="Tip('${escapedDownloadTip}')"
                               onmouseout="UnTip()">
                        <label for="avar${a.getIndex()}">${a.getDisplayName()}</label>
                        $unsafe{a.getTooltipImageHtml()}&nbsp;
                    </td>
                    <td>
                        <input type="text" name="start${a.getIndex()}" size="22" maxlength="40" value="${a.getStart()}"
                               onmouseover="Tip('${TemplateHelper.escapeTooltipForTip(a.getRangeTooltip())}')"
                               onmouseout="UnTip()">
                    </td>
                    <td>
                        <input type="text" name="stride${a.getIndex()}" size="7" maxlength="20" value="${a.getStride()}"
                               onmouseover="Tip('${TemplateHelper.escapeTooltipForTip(a.getRangeTooltip())}')"
                               onmouseout="UnTip()">
                    </td>
                    <td>
                        <input type="text" name="stop${a.getIndex()}" size="22" maxlength="40" value="${a.getStop()}"
                               onmouseover="Tip('${TemplateHelper.escapeTooltipForTip(a.getRangeTooltip())}')"
                               onmouseout="UnTip()">
                    </td>
                    <td>&nbsp;&nbsp;&nbsp;${a.getNValues()}</td>
                    <td>&nbsp;&nbsp;&nbsp;${a.getSpacing()}</td>
                </tr>
                <tr>
                    <td colspan="6">
                        $unsafe{a.getSliderHtml()}
                    </td>
                </tr>
            @endfor
        </table>

        <table class="compact nowrap">
            <tr>
                <td>
                    &nbsp;<br>$unsafe{TemplateHelper.getMessage(Message.EDD_GRID_GRID_VARIABLE_HTML, language)}&nbsp;
                    <input type="button" name="CheckAll"
                           value="${TemplateHelper.getMessage(Message.EDD_GRID_CHECK_ALL, language)}"
                           onclick="${checkAllJs}"
                           onmouseover="Tip('${TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.EDD_GRID_CHECK_ALL_TOOLTIP, language))}')"
                           onmouseout="UnTip()">
                    <input type="button" name="UncheckAll"
                           value="${TemplateHelper.getMessage(Message.EDD_GRID_UNCHECK_ALL, language)}"
                           onclick="${uncheckAllJs}"
                           onmouseover="Tip('${TemplateHelper.escapeTooltipForTip(TemplateHelper.getMessage(Message.EDD_GRID_UNCHECK_ALL_TOOLTIP, language))}')"
                           onmouseout="UnTip()">
                </td>
            </tr>
            @for(GriddapDataVariable d : dataVariables)
                <tr>
                    <td>
                        <input type="checkbox" name="dvar${d.getIndex()}" id="dvar${d.getIndex()}" value="${d.getName()}"
                               checked="${d.isChecked()}"
                               onmouseover="Tip('${escapedDownloadTip}')"
                               onmouseout="UnTip()">
                        <label for="dvar${d.getIndex()}">${d.getDisplayName()}</label>
                        $unsafe{d.getTooltipImageHtml()}
                    </td>
                </tr>
            @endfor
        </table>

        @template.components.file_type_selector(
            tErddapUrl=tErddapUrl,
            protocol="griddap",
            language=language,
            dataFileTypeDescriptions=dataFileTypeDescriptions,
            imageFileTypeDescriptions=imageFileTypeDescriptions,
            defaultFileTypeOption=defaultFileTypeOption
        )

        @template.components.form_actions(
            protocol="griddap",
            tErddapUrl=tErddapUrl,
            language=language,
            loggedInAs=loggedInAs,
            request=request,
            javaScript=javaScript
        )
    </form>
    <br>&nbsp;

    @if(sliderScriptHtml != null && !sliderScriptHtml.isEmpty())
        $unsafe{sliderScriptHtml}
    @endif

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
</div>
`)
