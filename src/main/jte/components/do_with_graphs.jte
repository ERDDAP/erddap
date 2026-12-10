@import com.cohort.util.String2
@import gov.noaa.pfel.erddap.jte.TemplateHelper
@import gov.noaa.pfel.erddap.util.EDMessages.Message

@param String tErddapUrl = ""
@param int language = 0

!{
    String doWithGraphsHtml = String2.replaceAll(
        TemplateHelper.getFormated(
            TemplateHelper.getMessage(Message.DO_WITH_GRAPHS, language),
            tErddapUrl),
        "&erddapUrl;",
        tErddapUrl);
}
$unsafe{doWithGraphsHtml}
