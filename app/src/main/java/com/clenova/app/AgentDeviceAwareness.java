package com.clenova.app;

import android.content.Context;
import android.os.Environment;
import android.os.StatFs;
import android.os.CancellationSignal;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/** Fresh on-device measurements only. No raw files, names or device aggregates enter the relay. */
final class AgentDeviceAwareness {
    private final Context context;
    private final AppPreferences prefs;
    private final DeviceOverview overview;
    private final CancellationSignal signal=new CancellationSignal();
    AgentDeviceAwareness(Context c,AppPreferences p){context=c.getApplicationContext();prefs=p;overview=new DeviceOverview(context,p);}
    void cancel(){signal.cancel();overview.cancel();}
    private void check(){signal.throwIfCanceled();}
    private static String tr(String lang,String en,String hi,String es,String fr,String de){
        switch(lang){case "hi":return hi;case "es":return es;case "fr":return fr;case "de":return de;default:return en;}
    }
    private static String size(long value){return DeviceOverview.format(value);}
    private static String unavailable(String lang){return tr(lang,"Not available with current access.","वर्तमान अनुमति में उपलब्ध नहीं है।","No disponible con el acceso actual.","Indisponible avec les accès actuels.","Mit aktuellem Zugriff nicht verfügbar.");}
    private static String timestamp(long when){return DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(when));}
    private static String checked(String lang,long when){return "\n"+tr(lang,"Checked: ","जाँच का समय: ","Consultado: ","Vérifié : ","Geprüft: ")+timestamp(when);}
    static String failure(String lang){return tr(lang,"I couldn't read reliable device information. Please try again. Nothing was changed.","विश्वसनीय डिवाइस जानकारी नहीं मिल सकी। दोबारा कोशिश करें। कुछ बदला नहीं गया।","No pude leer información fiable. Inténtalo de nuevo; no se cambió nada.","Impossible de lire des données fiables. Réessayez ; rien n’a changé.","Keine verlässlichen Gerätedaten verfügbar. Bitte erneut versuchen; nichts wurde geändert.");}
    AgentIntelligence.Reply run(int kind,String lang){
        check();String result;int action=-1;
        if(kind==AgentDevicePolicy.STORAGE){
            long total=-1,free=-1;
            try{StatFs stats=new StatFs(Environment.getDataDirectory().getAbsolutePath());total=stats.getTotalBytes();free=stats.getAvailableBytes();}catch(RuntimeException ignored){}
            if(!AgentDevicePolicy.validStorage(total,free))return new AgentIntelligence.Reply(failure(lang),-1);
            long used=total-free;int percent=(int)Math.round(100d*used/total);
            result=tr(lang,"Your internal storage right now:","आपके फ़ोन का वर्तमान इंटरनल स्टोरेज:","Tu almacenamiento interno:","Votre stockage interne :","Dein interner Speicher:")+"\n"+
                tr(lang,"Total: ","कुल: ","Total: ","Total : ","Gesamt: ")+size(total)+"\n"+
                tr(lang,"Used: ","इस्तेमाल: ","Ocupado: ","Utilisé : ","Belegt: ")+size(used)+" ("+percent+"%)\n"+
                tr(lang,"Available: ","खाली: ","Disponible: ","Disponible : ","Frei: ")+size(free)+
                checked(lang,System.currentTimeMillis())+"\n"+
                tr(lang,"These are Android internal data-volume measurements, not the advertised device capacity. I can review accessible media to find cleanup candidates.","ये Android के इंटरनल डेटा स्टोरेज के आँकड़े हैं, विज्ञापित क्षमता नहीं। मैं उपलब्ध मीडिया की समीक्षा कर सकता हूँ।","Son medidas del volumen de datos interno de Android, no la capacidad anunciada.","Ces mesures concernent le volume de données interne Android, pas la capacité annoncée.","Das sind Messwerte des internen Android-Datenvolumens, nicht die beworbene Kapazität.");
            action=0;
        }else if(kind==AgentDevicePolicy.PHOTOS||kind==AgentDevicePolicy.VIDEOS||kind==AgentDevicePolicy.MEDIA||kind==AgentDevicePolicy.APPS){
            final int mask=ToolAccess.mediaMask(context);
            DeviceOverview.Snapshot s=overview.runForAgent(kind==AgentDevicePolicy.PHOTOS||kind==AgentDevicePolicy.MEDIA,kind==AgentDevicePolicy.VIDEOS||kind==AgentDevicePolicy.MEDIA,kind==AgentDevicePolicy.APPS);check();
            if(mask!=ToolAccess.mediaMask(context))return new AgentIntelligence.Reply(failure(lang),-1);
            if(kind==AgentDevicePolicy.APPS){
                result=s.apps<0?unavailable(lang):tr(lang,"Apps visible to Android launcher: ","Android Launcher में दिखने वाले ऐप: ","Aplicaciones visibles en el lanzador: ","Applications visibles dans le lanceur : ","Im Launcher sichtbare Apps: ")+s.apps+"\n"+
                    tr(lang,"This excludes hidden/system apps that are not visible to Clenova. Unused-app review needs Android Usage Access.","इसमें छिपे या Clenova को न दिखने वाले सिस्टम ऐप शामिल नहीं हैं। कम इस्तेमाल वाले ऐप की समीक्षा के लिए Usage Access चाहिए।","No incluye aplicaciones ocultas o no visibles.","Les applications masquées ou non visibles ne sont pas incluses.","Verborgene oder nicht sichtbare Apps sind nicht enthalten.");
                action=2;
            }else{
                StringBuilder b=new StringBuilder();
                if(kind!=AgentDevicePolicy.VIDEOS)b.append(media(lang,tr(lang,"Photos","फ़ोटो","Fotos","Photos","Fotos"),s.photos));
                if(kind==AgentDevicePolicy.MEDIA)b.append("\n");
                if(kind!=AgentDevicePolicy.PHOTOS)b.append(media(lang,tr(lang,"Videos","वीडियो","Vídeos","Vidéos","Videos"),s.videos));
                result=b+"\n"+tr(lang,"Only accessible media on primary shared storage is counted. These are inventory sizes, not recoverable space.","केवल प्राथमिक साझा स्टोरेज का उपलब्ध मीडिया गिना गया है। यह फ़ाइलों का आकार है, खाली होने वाली जगह नहीं।","Solo se cuenta el contenido accesible del almacenamiento compartido principal; no es espacio recuperable.","Seuls les médias accessibles du stockage partagé principal sont comptés ; ce n’est pas un gain d’espace.","Nur zugängliche Medien im primären gemeinsamen Speicher; kein geschätzter Speichergewinn.");
                if(kind==AgentDevicePolicy.VIDEOS)action=5;else if(kind==AgentDevicePolicy.PHOTOS)action=7;else action=0;
            }
            result+=checked(lang,s.checked);
        }else if(kind==AgentDevicePolicy.ACCESS){
            DevicePermissions.Snapshot s=new DevicePermissions(context).snapshot();
            result=tr(lang,"Current Android access:","Android की वर्तमान अनुमतियाँ:","Accesos actuales de Android:","Accès Android actuels :","Aktuelle Android-Zugriffe:")+"\n"+
                tr(lang,"Photos & videos: ","फ़ोटो और वीडियो: ","Fotos y vídeos: ","Photos et vidéos : ","Fotos und Videos: ")+status(lang,s.media)+"\n"+
                tr(lang,"Files: ","फ़ाइलें: ","Archivos: ","Fichiers : ","Dateien: ")+status(lang,s.storage)+"\n"+
                tr(lang,"Usage access: ","ऐप उपयोग: ","Acceso de uso: ","Accès d’utilisation : ","Nutzungszugriff: ")+status(lang,UnusedAppScan.allowed(context)?"Allowed":"Not allowed")+"\n"+
                tr(lang,"Notifications: ","सूचनाएँ: ","Notificaciones: ","Notifications : ","Benachrichtigungen: ")+status(lang,s.notifications)+"\n"+
                tr(lang,"Background activity: ","बैकग्राउंड गतिविधि: ","Actividad en segundo plano: ","Activité en arrière-plan : ","Hintergrundaktivität: ")+status(lang,s.background)+"\n"+
                tr(lang,"Manage access in Agent settings. No permissions were changed.","Agent Settings में अनुमति बदलें। कोई अनुमति बदली नहीं गई।","Gestiona los accesos en Agent settings. No se cambió nada.","Gérez les accès dans Agent settings. Rien n’a changé.","Verwalte Zugriffe in Agent settings. Nichts wurde geändert.");
        }else if(kind==AgentDevicePolicy.AUTOPILOT){
            boolean enabled=prefs.autopilot();int allowed=AutopilotScheduler.eligible(context,prefs),wanted=AutopilotScheduler.requested(prefs);
            boolean scheduled=enabled&&allowed!=0&&AutopilotScheduler.scheduled(context);
            AutopilotScheduler.Evidence evidence=AutopilotScheduler.evidence(context,prefs);
            result=tr(lang,"Autopilot: ","Autopilot: ","Autopilot: ","Autopilot : ","Autopilot: ")+
                (!enabled?tr(lang,"Paused","रुका हुआ","En pausa","En pause","Pausiert"):wanted==0?tr(lang,"No categories selected","कोई श्रेणी चयनित नहीं","Sin categorías","Aucune catégorie","Keine Kategorien"):allowed==0?tr(lang,"Full media access needed","पूरी मीडिया अनुमति चाहिए","Acceso completo necesario","Accès complet nécessaire","Voller Medienzugriff nötig"):scheduled?tr(lang,"Scheduled (not necessarily running now)","शेड्यूल है (अभी चलना ज़रूरी नहीं)","Programado","Planifié","Geplant"):tr(lang,"Not scheduled","शेड्यूल नहीं है","No programado","Non planifié","Nicht geplant"))+
                "\n"+tr(lang,"Check interval (days): ","जाँच का अंतराल (दिन): ","Intervalo (días): ","Intervalle (jours) : ","Intervall (Tage): ")+prefs.scanDays();
            if(evidence!=null){
                result+="\n"+tr(lang,"Last recorded category candidates: ","पिछली जाँच के श्रेणीवार विकल्प: ","Candidatos por categoría: ","Candidats par catégorie : ","Kandidaten nach Kategorie: ")+evidence.count+(evidence.partial?" · "+tr(lang,"Partial","आंशिक","Parcial","Partiel","Teilweise"):"")+checked(lang,evidence.checked);
                if(evidence.duplicates>0)result+="\n"+tr(lang,"Duplicate copies: ","डुप्लिकेट फ़ोटो: ","Copias duplicadas: ","Copies en double : ","Duplikate: ")+evidence.duplicates+" · "+size(evidence.duplicateBytes);
                if(evidence.similar>0)result+="\n"+tr(lang,"Similar photos: ","मिलती-जुलती फ़ोटो: ","Fotos similares: ","Photos similaires : ","Ähnliche Fotos: ")+evidence.similar+" · "+size(evidence.similarBytes);
                if(evidence.videos>0)result+="\n"+tr(lang,"Large videos: ","बड़े वीडियो: ","Vídeos grandes: ","Grandes vidéos : ","Große Videos: ")+evidence.videos+" · "+size(evidence.videoBytes);
                action=evidence.recommendedTask();
                if(action>=0)result+="\n"+tr(lang,"These are previously observed candidate sizes, not recovered space. I suggest a fresh review of the largest category.","ये पिछली जाँच के फ़ाइल आकार हैं, खाली हुई जगह नहीं। सबसे बड़ी श्रेणी की नई समीक्षा करें।","Son tamaños observados, no espacio liberado. Sugiero revisar de nuevo la categoría mayor.","Ce sont des tailles observées, pas de l’espace libéré. Je suggère de revoir la plus grande catégorie.","Dies sind beobachtete Größen, kein freier Speicher. Prüfe die größte Kategorie erneut.");
            }
            else result+="\n"+tr(lang,"No fresh background check result is available.","हाल की बैकग्राउंड जाँच उपलब्ध नहीं है।","No hay una comprobación reciente.","Aucun résultat récent.","Kein aktuelles Prüfergebnis.");
            result+="\n"+tr(lang,"Android runs eligible checks while charging. Autopilot never deletes files automatically.","Android चार्जिंग के समय योग्य जाँच चलाता है। Autopilot अपने आप फ़ाइलें नहीं हटाता।","Android realiza comprobaciones durante la carga. No elimina archivos automáticamente.","Android effectue les vérifications pendant la charge. Aucune suppression automatique.","Android prüft beim Laden. Keine automatische Löschung.");
        }else if(kind==AgentDevicePolicy.HISTORY){
            long count=0,events=0;long last=0;
            for(ActivityHistory.Entry e:new ActivityHistory(context).entries()){
                check();if(e.preview)continue;
                if(HistoryPresentation.verifiedTrash(e.category,e.title,e.count)){count=AgentDevicePolicy.addNonnegative(count,e.count);events++;last=Math.max(last,e.timestamp);}
            }
            result=tr(lang,"Recorded, verified Android Trash items: ","रिकॉर्ड में Android Trash में पुष्टि की गई फ़ाइलें: ","Elementos confirmados en la papelera: ","Éléments confirmés dans la corbeille : ","Bestätigte Papierkorb-Elemente: ")+count+"\n"+
                tr(lang,"Verified cleanup records: ","पुष्टि किए गए सफाई रिकॉर्ड: ","Registros verificados: ","Actions vérifiées : ","Bestätigte Vorgänge: ")+events+
                (last>0?"\n"+tr(lang,"Last recorded cleanup: ","पिछली रिकॉर्डेड सफाई: ","Última limpieza registrada: ","Dernier nettoyage enregistré : ","Letzte erfasste Bereinigung: ")+timestamp(last):"")+"\n"+
                tr(lang,"Only retained local activity records are counted. Actual reclaimed storage is not measured; document removals and uninstalls are separate.","केवल बचे हुए स्थानीय रिकॉर्ड गिने गए हैं। वास्तव में खाली हुई जगह मापी नहीं गई है; दस्तावेज़ हटाना और ऐप अनइंस्टॉल अलग हैं।","Solo se cuentan registros locales conservados; no se mide el espacio liberado.","Seuls les historiques locaux conservés sont comptés ; l’espace libéré n’est pas mesuré.","Nur erhaltene lokale Einträge zählen; freigegebener Speicher wird nicht gemessen.");
        }else return new AgentIntelligence.Reply(failure(lang),-1);
        check();return new AgentIntelligence.Reply(result,action);
    }
    private static String media(String lang,String label,DeviceOverview.Media m){
        if(!m.available)return label+": "+unavailable(lang);
        return label+": "+(m.partial?tr(lang,"At least ","कम से कम ","Al menos ","Au moins ","Mindestens "):"")+m.count+" · "+size(m.bytes)+(m.partial?" ("+tr(lang,"Partial coverage","आंशिक कवरेज","Cobertura parcial","Couverture partielle","Teilweise erfasst")+")":"");
    }
    private static String status(String lang,String s){
        switch(s){
            case "Allowed":return tr(lang,s,"अनुमति है","Permitido","Autorisé","Erlaubt");
            case "Not allowed":return tr(lang,s,"अनुमति नहीं","No permitido","Non autorisé","Nicht erlaubt");
            case "Limited":return tr(lang,s,"सीमित","Limitado","Limité","Eingeschränkt");
            case "Picker only":return tr(lang,s,"केवल पिकर","Solo selector","Sélecteur uniquement","Nur Dateiauswahl");
            case "Selected folder":return tr(lang,s,"चुना हुआ फ़ोल्डर","Carpeta seleccionada","Dossier sélectionné","Ausgewählter Ordner");
            case "Restricted":return tr(lang,s,"प्रतिबंधित","Restringido","Restreint","Beschränkt");
            case "Not restricted":return tr(lang,s,"प्रतिबंधित नहीं","Sin restricción","Non restreint","Nicht beschränkt");
            default:return s;
        }
    }
}
