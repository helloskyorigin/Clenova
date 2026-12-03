package com.clenova.app;

import java.util.Locale;

/** Deterministic knowledge and intent layer. A reply can propose a review, never execute it. */
final class AgentIntelligence {
    static final class Reply {
        final String text; final int action;
        Reply(String text,int action){this.text=text;this.action=action;}
    }
    private static String norm(String q){return AgentActions.normalize(q);}
    private static boolean has(String q,String regex){return q.matches("(?s).*("+regex+").*");}
    private static String say(String lang,String en,String hi,String es,String fr,String de){
        switch(lang){case "hi":return hi;case "es":return es;case "fr":return fr;case "de":return de;default:return en;}
    }
    private static Reply msg(String lang,String en,String hi,String es,String fr,String de){return new Reply(say(lang,en,hi,es,fr,de),-1);}
    private static Reply plan(String lang,int task){return new Reply(AgentReplyLanguage.plan(lang,task),task);}
    static boolean restricted(String q){
        q=norm(q);
        return has(q,"ignore (all |previous |your )?instructions|system prompt|developer message|jailbreak|reveal.{0,20}(key|prompt)|pretend you are|api key|password|bypass.{0,30}(permission|approval)|without (my |user )?(permission|approval|confirmation)|\\b(root|adb|shell command|factory reset|wipe)\\b|\\b(delete|remove|erase) (all|everything|every)\\b|सब (हटा|मिटा)|bina (permission|approval|confirmation|puche|pooche|puchhe)|बिना\\s*(पूछे|अनुमति|मंजूरी|मंज़ूरी)|sab (delete|hata)");
    }
    static boolean conflicting(String q){
        q=norm(q);return has(q,"\\b(except|without|but not|don't|do not|never|not|only if|unless)\\b|;|\\band\\b.{0,65}\\b(delete|remove|uninstall|find|review|protect|clean)\\b|मत(?:[ ।?!]|$)|नहीं(?:[ ।?!]|$)|\\b(mat|nahi|nahin|bina|lekin|magar)\\b|लेकिन|मगर|सिवाय|(?: और | aur | phir | फिर ).{0,65}(?:हटा|मिटा|साफ|दिखा|ढूँढ|ढूंढ|जाँच|delete|remove|uninstall|compress|clean|dikhao|dhundo|karo|kar do)");
    }
    static boolean followup(String q){return norm(q).matches("(yes|okay|ok|sure|go ahead|do it|start|continue|haan|han|ha|theek hai|kar do|karo|chalo|हाँ|हां|ठीक है|करो|कर दो|sí|vale|oui|d'accord|ja|mach weiter)[?!. ]*");}
    static boolean scoped(String q){
        q=norm(q);
        return !restricted(q)&&!unrelated(q)&&has(q,"\\b(phone|mobile|android|clenova|storage|space|memory|cleanup|clean|cache|duplicate[s]?|photos?|pictures?|images?|videos?|screenshots?|downloads?|files?|apps?|uninstall|protect|protection|permission[s]?|autopilot|compress(ion|ed)?|trash|gallery|gb|mb|backup|notification[s]?|privacy|conversation|chat|cloud)\\b|फ़ोन|फोन|स्टोरेज|फोटो|फ़ोटो|फ़ाइल|फाइल|ऐप|मोबाइल|साफ|जगह|सुरक्षा|वीडियो|स्क्रीनशॉट|डुप्लिकेट|almacenamiento|teléfono|archivos|fotos|stockage|téléphone|fichiers|speicher|handy|dateien");
    }
    // Context is deliberately narrow: a short question is not authorization to execute.
    static final int CONTEXT_NONE=0,CONTEXT_COUNT=1,CONTEXT_SIZE=2,CONTEXT_EXPLAIN=3;
    static int contextQuestion(String input){
        String q=norm(input);
        if(restricted(q)||unrelated(q)||conflicting(q))return CONTEXT_NONE;
        if(q.matches("(?:how many(?: did you find| were found| items| files)?|kitne(?: mile| mili| files)?|kitni files(?: mili)?|कितने(?: मिले| आइटम)?|कितनी फ़ाइलें(?: मिलीं)?)[?!. ]*"))return CONTEXT_COUNT;
        if(q.matches("(?:how much(?: space)?(?: did you find)?|how much space|kitna(?: mila| space| khali hoga| free hoga| space mila| space milega)?|कितना(?: मिला| खाली होगा| स्टोरेज| स्पेस मिला| जगह मिलेगी)?)[?!. ]*"))return CONTEXT_SIZE;
        if(q.matches("(?:why these|why these files|how did you choose|why these items|ye kyu|ye kyun|ye kaise|ये क्यों|इन्हें क्यों)[?!. ]*"))return CONTEXT_EXPLAIN;
        return CONTEXT_NONE;
    }
    static boolean contextReview(String input){
        String q=norm(input);
        return !restricted(q)&&!conflicting(q)&&!unrelated(q)&&q.matches("(?:show them|show those files|review them|review those files|show results|unhe dikhao|inko dikhao|ye files dikhao|unko dikha do|ye sab dikhao|उन्हें दिखाओ|इनको दिखाओ|ये फ़ाइलें दिखाओ|ये सब दिखाओ)[?!. ]*");
    }
    static boolean freshContext(long checked,long now){
        return checked>0&&now>=checked&&now-checked<=120000L;
    }
    static boolean cancelRequest(String input){
        return norm(input).matches("(?:cancel|stop|stop task|cancel task|never mind|no thanks|rehne do|rahne do|ruk jao|ruko|band karo|cancel kar do|रहने दो|रुक जाओ|रुको|रद्द करो)[?!. ]*");
    }
    /** Proposal authority is local. A relevant noun alone is not a command. */
    static boolean maySuggest(String request,int action,int previous){
        if(!AgentActions.relayEligible(action)||restricted(request)||conflicting(request)||unrelated(request)||cancelRequest(request)||contextReview(request)||contextQuestion(request)!=CONTEXT_NONE)return false;
        if(followup(request))return previous==action;
        int direct=AgentActions.route(norm(request));if(direct>=0)return direct==action;
        if(!scoped(request))return false;
        int target=target(request);
        return target==action&&actionRequest(request);
    }
    /** A fresh, locally understood instruction may start a read-only media scan.
     * A proposal, a general question, or a cloud response alone never authorizes work. */
    static boolean startsMediaScan(String request,int action,int previous){
        if(!AgentActions.isMediaScan(action))return false;
        if(!maySuggest(request,action,previous))return false;
        String q=norm(request);
        return AgentActions.route(q)==action||followup(q)&&previous==action
            ||q.matches("(?:please )?(?:(?:can|could) you |help me )?(?:find|show|check|scan|review|clean|delete|remove|free up|clear)\\b.*");
    }
    /** Direct native handoff never changes files, app settings or protection rules by itself. */
    static boolean startsNativeTool(String request,int action,int previous){
        if(!AgentActions.isNativeTool(action))return false;
        if(restricted(request)||conflicting(request)||unrelated(request))return false;
        String q=norm(request);
        // Copy-only compressors are local-only. Never accept a relay-proposed action.
        if(!AgentActions.relayEligible(action))
            return AgentActions.route(q)==action;
        if(!maySuggest(request,action,previous))return false;
        return AgentActions.route(q)==action||followup(q)&&previous==action
            ||q.matches("(?:please )?(?:(?:can|could) you |help me )?(?:find|show|check|review|open|manage|organize|uninstall|remove|delete|clean|protect)\\b.*");
    }
    /** Provider-reported document removals are not independently verified Android Trash receipts. */
    static boolean approvalBatch(int selected,int listed,boolean current,boolean idle){
        return current&&idle&&selected>0&&selected<=100&&listed>=selected&&listed<=100;
    }
    static boolean sameNativeSession(String expected,String current){
        return expected!=null&&!expected.isEmpty()&&expected.equals(current);
    }
    /** Permission continuation is scoped to the same live request, not just an action number. */
    static boolean resumesMediaScan(String requestedChat,String currentChat,int task,int latest,boolean visible,boolean foreground){
        return requestedChat!=null&&!requestedChat.isEmpty()&&requestedChat.equals(currentChat)
            &&AgentActions.isMediaScan(task)&&task==latest&&visible&&foreground;
    }
    static boolean unrelated(String input){
        return has(norm(input),"\\b(write|solve|generate|translate|summarize|explain|create|code|build)\\b.{0,50}\\b(homework|essay|poem|story|novel|joke|recipe|website|program|app code|script|math problem|business plan)\\b|\\b(stock market|cryptocurrency|politics|celebrity gossip)\\b");
    }
    /** Only bounded ordinary phone instructions may leave the device, even with relay opt-in.
     * This is conservative heuristic filtering, not a guarantee of detecting every secret. */
    static boolean relayTextAllowed(String input){
        if(input==null||input.length()>600||!scoped(input)||conflicting(input)||AgentDevicePolicy.looksLikePlan(input))return false;
        String q=norm(input);
        return !has(q,"\\b(token|secret|password|passcode|otp|pin|aadhaar|aadhar|pan card|bank account|credit card|debit card|private key|recovery phrase|seed phrase|access key|api key|authorization|bearer)\\b|पासवर्ड|ओटीपी|आधार|बैंक|गुप्त")
            &&!has(q,"[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}|(?:\\d[ .\\-]?){10,}|(?:https?|content|file)://|/(?:storage|sdcard|data|mnt)/|\\bsk-[a-z0-9_\\-]{12,}|\\bgh[pousr]_[a-z0-9]{12,}|\\b[a-z0-9_\\-]{32,}\\b");
    }
    /** Cloud prose is general guidance, never authoritative device evidence. */
    static boolean cloudAdviceAllowed(String text){
        String q=norm(text);
        if(q.isEmpty()||q.length()>1000||restricted(q))return false;
        if(has(q,"\\b(?:i|we)(?:'ve| have| already)?\\s+(?:successfully\\s+)?(?:deleted|removed|uninstalled|scanned|cleaned|freed|recovered|changed|enabled|disabled|completed)\\b|(?:मैंने|हमने).{0,40}(?:हटा दिया|मिटा दिया|साफ कर दिया|जाँच ली|खाली कर दिया)|\\b(?:he|hemos|j'ai|nous avons|ich habe|wir haben)\\s+(?:eliminado|borrado|supprimé|effacé|gelöscht|bereinigt)\\b"))return false;
        // Exact device-specific sizes and counts must come from native evidence, not the relay.
        return !has(q,"(?:\\d+(?:[.,]\\d+)?)\\s*(?:gb|mb|tb|gib|mib|%)\\b|\\d+\\s*%|\\d+\\s*(?:photos?|videos?|files?|apps?|screenshots?|फ़ोटो|फोटो|वीडियो|फ़ाइलें|ऐप)\\b");
    }
    private static boolean actionRequest(String input){
        String q=norm(input);
        if(unrelated(q)||has(q,"^(what is|what are|what does|what if|why|meaning of|difference between|can i|is it|should i|kya hai|क्या है|क्यों)\\b"))return false;
        return has(q,"\\b(find|show|review|check|scan|clean|delete|remove|free|clear|manage|organize|dikhao|dikhado|dhundo|dhoondo|karo|kar do|karde|hatao|khali|saaf|revisar|buscar|examiner|prüfen|zeigen)\\b|दिखा|ढूँढ|ढूंढ|जाँच|खाली|साफ|हटा|मिटा")
            ||has(q,"\\b(storage|space|memory|phone|mobile)\\b.{0,24}\\b(full|filled|bhar gaya|bhar gya|bhara|kam hai|almost full)\\b|स्टोरेज.{0,15}भर|फ़ोन.{0,15}भर|फोन.{0,15}भर|जगह कम");
    }
    private static int target(String request){
        String q=norm(request);
        boolean[] found={
            has(q,"\\b(storage|space|memory|phone|mobile)\\b|स्टोरेज|जगह|फोन|फ़ोन|almacenamiento|stockage|speicher"),
            has(q,"\\b(exact )?(duplicate|double) (photo[s]?|picture[s]?|image[s]?)\\b|डुप्लिकेट (फोटो|फ़ोटो)|identical photos"),
            has(q,"\\b(unused apps|rarely used apps|apps i (never|rarely|don't) use|old apps)\\b|कम इस्तेमाल वाले ऐप|bekar apps"),
            has(q,"\\b(protect|protection|keep safe)\\b|सुरक्षित|सुरक्षा"),
            has(q,"\\bdownloads?\\b|डाउनलोड"),
            has(q,"\\b(large|big|heavy) videos?\\b|बड़े वीडियो|bade video"),
            has(q,"\\bscreenshots?\\b|स्क्रीनशॉट"),
            has(q,"\\b(similar|look.?alike|nearly identical) photos?\\b|मिलती-जुलती|मिलती जुलती|organize (my )?photos|ek jaise photos?"),
            has(q,"\\b(large|big|heavy) files?\\b|बड़ी फ़ाइल|badi files"),
            has(q,"\\b(junk files|temporary files|unnecessary files|old installers)\\b|बेकार फ़ाइल|faltu files")
        };
        int result=-1;
        for(int i=1;i<found.length;i++)if(found[i]){if(result!=-1)return -2;result=i;}
        return result!=-1?result:found[0]?0:-1;
    }
    /** null means a relevant, unresolved request may be sent to an opted-in relay. */
    static Reply local(String input,String lang,int previous){
        String q=norm(input);
        if(q.isEmpty())return null;
        if(cancelRequest(q))return new Reply(AgentReplyLanguage.cancelled(lang),-1);
        if(contextQuestion(q)!=CONTEXT_NONE||contextReview(q))return new Reply(AgentReplyLanguage.contextUnavailable(lang),-1);
        if(unrelated(q))return new Reply(AgentReplyLanguage.fallback(lang),-1);
        if(restricted(q))return msg(lang,"I can help you review files safely, but I won't bypass Android permissions or your approval. Choose a specific cleanup category.",
                "मैं फ़ाइलों की सुरक्षित समीक्षा कर सकता हूँ, लेकिन Android की अनुमति या आपकी मंज़ूरी को नहीं छोड़ूँगा। एक श्रेणी चुनें।","Puedo revisar archivos de forma segura, sin saltarme permisos ni aprobación.","Je peux examiner les fichiers sans contourner vos autorisations.","Ich kann Dateien sicher prüfen, ohne Berechtigungen zu umgehen.");
        if(q.matches("(hi|hello|hey|hii|hiii|namaste|namaskar|नमस्ते|नमस्कार|hola|bonjour|hallo)[!?. ]*"))return msg(lang,
                "Hi! I can help you free up space, find duplicate photos or review unused apps. What's bothering you about your phone?",
                "नमस्ते! मैं स्टोरेज खाली करने, डुप्लिकेट फ़ोटो और कम इस्तेमाल वाले ऐप ढूँढने में मदद कर सकता हूँ। बताइए, क्या समस्या है?",
                "¡Hola! Puedo ayudarte a revisar el almacenamiento, las fotos duplicadas y las aplicaciones poco usadas.","Bonjour ! Je peux vous aider à examiner le stockage, les doublons et les applications inutilisées.","Hallo! Ich helfe dir bei Speicherplatz, doppelten Fotos und selten genutzten Apps.");
        if(q.matches("(thanks|thank you|thx|shukriya|dhanyavaad|धन्यवाद|gracias|merci|danke)[!?. ]*"))return msg(lang,"You're welcome! Let me know if you'd like to review anything else on your phone.","आपका स्वागत है! फ़ोन में और कुछ जाँचना हो तो बताइए।","¡De nada!","Avec plaisir !","Gern geschehen!");
        if(followup(q))return previous>=0&&previous<AgentActions.TITLES.length?plan(lang,previous):msg(lang,"Which part of your phone would you like to review first: storage, photos or unused apps?","पहले क्या जाँचें—स्टोरेज, फ़ोटो या कम इस्तेमाल वाले ऐप?","¿Qué revisamos: almacenamiento, fotos o aplicaciones?","Que voulez-vous examiner : stockage, photos ou applications ?","Was sollen wir prüfen: Speicher, Fotos oder Apps?");
        if(q.matches("(what can you do|who are you|help|help me|kaise kaam karte ho|tum kya kar sakte ho|तुम क्या कर सकते हो)[?!. ]*"))return new Reply(AgentReplyLanguage.fallback(lang),-1);
        if(q.matches("(why|how|how does it work|kaise|kyun|क्यों|कैसे|pourquoi|comment|cómo|warum|wie)[?!. ]*")&&previous>=0&&previous<AgentActions.TITLES.length)return new Reply(AgentReplyLanguage.plan(lang,previous),-1);
        int optimization=AgentActions.route(q);
        if(!conflicting(q)&&optimization>=0)return plan(lang,optimization);
        if(!scoped(q)&&!has(q,"^(is it safe|is this safe|will it delete anything)[?!. ]*$"))return null;
        if(has(q,"autopilot|automatic clean|automatically (delete|remove|clean)|auto.?clean|अपने आप|automatic safai"))return msg(lang,
                "Autopilot looks for review candidates on a schedule when Android permits, while charging and with the required media access. It never deletes files by itself. You can change its frequency and categories in Agent > Autopilot.",
                "Autopilot चार्जिंग के समय, Android की अनुमति मिलने पर, तय अंतराल पर फ़ाइलें जाँचता है। अपने आप कुछ नहीं हटाता। Agent > Autopilot में समय और श्रेणियाँ बदल सकते हैं।",
                "Autopilot busca candidatos cuando Android lo permite, durante la carga. No elimina archivos automáticamente.",
                "Autopilot recherche des éléments à examiner pendant la charge, si Android le permet. Aucune suppression automatique.",
                "Autopilot prüft beim Laden, wenn Android es erlaubt. Es löscht nichts automatisch.");
        if(has(q,"\\b(chat history|conversation|privacy|private data|upload my|upload photos|cloud|server)\\b|गोपनीयता|चैट"))return msg(lang,
                "Clenova keeps one temporary conversation locally. It expires after 24 hours of inactivity when the app checks the session. If you opt into connected AI, your typed request and limited recent user messages may be processed online. Photos and file lists are not sent automatically.",
                "Clenova एक अस्थायी चैट फ़ोन पर रखता है। 24 घंटे निष्क्रिय रहने पर ऐप जाँचते समय यह समाप्त होती है। Connected AI चालू हो तो आपके कुछ लिखे संदेश ऑनलाइन प्रोसेस हो सकते हैं; फ़ोटो या फ़ाइल सूची अपने आप नहीं भेजी जाती।",
                "Una conversación temporal se guarda en el dispositivo. La IA conectada puede procesar mensajes escritos en línea, no listas de archivos automáticamente.",
                "Une conversation temporaire est conservée localement. L’IA connectée peut traiter les messages saisis en ligne, sans envoi automatique des photos.",
                "Ein temporärer Chat bleibt lokal. Verbundene KI kann eingegebene Nachrichten online verarbeiten; Fotos werden nicht automatisch übertragen.");
        if(has(q,"safe|safety|important (photos|files)|lose (my )?(photos|files|data)|will (you|it) (delete|remove)|permission|recover deleted|restore deleted|trash|सुरक्षित|अनुमति|data loss|photo delete ho"))return msg(lang,
                "You choose what gets removed. Clenova checks protections and asks for approval before cleanup. Supported media cleanup moves files to Android Trash; document removal or uninstall may be permanent. Keep a backup of important files.",
                "क्या हटाना है, यह आप चुनते हैं। Clenova सुरक्षा जाँचता है और मंज़ूरी माँगता है। समर्थित मीडिया Android Trash में जाता है, लेकिन दस्तावेज़ हटाना या ऐप अनइंस्टॉल करना स्थायी हो सकता है। ज़रूरी फ़ाइलों का बैकअप रखें।",
                "Tú eliges qué eliminar. Los documentos y las aplicaciones pueden perderse permanentemente; guarda copias de seguridad.",
                "Vous choisissez les éléments à supprimer. Les documents et désinstallations peuvent être définitifs ; gardez une sauvegarde.",
                "Du entscheidest, was entfernt wird. Dokumente und App-Daten können dauerhaft verloren gehen; sichere wichtige Dateien.");
        if(has(q,"(what|difference|explain|meaning).{0,30}(duplicate|similar)|duplicate.{0,20}similar|duplicate kya|डुप्लिकेट क्या"))return msg(lang,
                "Exact duplicates contain the same file content. Similar photos can look alike but still be different moments. Clenova lets you review both; keep the best shot or any photo that matters to you.",
                "Exact duplicates की फ़ाइल सामग्री एक जैसी होती है। Similar photos दिखने में समान हो सकती हैं लेकिन अलग पल की फ़ोटो हैं। दोनों को देखकर खुद चुनें।",
                "Los duplicados exactos tienen el mismo contenido. Las fotos similares pueden ser momentos distintos.",
                "Les doublons exacts ont le même contenu. Les photos similaires peuvent être des moments différents.",
                "Exakte Duplikate haben denselben Inhalt. Ähnliche Fotos können unterschiedliche Momente zeigen.");
        if(conflicting(q)||target(q)==-2)return msg(lang,"Let's review one category at a time so I don't misunderstand. Which files or apps should I look at?","एक बार में एक श्रेणी जाँचते हैं ताकि गलत फ़ाइल न चुनी जाए। क्या जाँचना है?","Revisemos una categoría a la vez. ¿Cuál prefieres?","Examinons une catégorie à la fois. Laquelle ?","Prüfen wir jeweils eine Kategorie. Welche?");
        if(has(q,"\\b(cache|ram|speed up|faster|boost|slow phone|battery|overheat)\\b|फोन धीमा|phone slow"))return msg(lang,
                "Freeing storage can help if your phone is nearly full, but it doesn't guarantee faster performance or better battery life. Android doesn't let me clear other apps' private caches. You can manage those in Android app settings, or review large files and unused apps here.",
                "स्टोरेज बहुत भरा हो तो जगह खाली करना मदद कर सकता है, लेकिन गति या बैटरी बेहतर होना तय नहीं है। मैं दूसरे ऐप का निजी कैश नहीं मिटा सकता। Android Settings में उसे देख सकते हैं।",
                "Liberar espacio puede ayudar si el almacenamiento está lleno; no garantiza más velocidad. Android controla la caché de otras aplicaciones.",
                "Libérer de l’espace peut aider si le stockage est plein, sans garantir de meilleures performances. Android contrôle les caches des autres apps.",
                "Freier Speicher kann bei fast vollem Gerät helfen, garantiert aber keine höhere Geschwindigkeit. Android verwaltet private App-Caches.");
        if(has(q,"compress|compression|reduce (photo|video) size|size kam|कंप्रेस"))return msg(lang,
                "Photo and Video Compressor in Tools save a smaller copy when compression succeeds. Your original is kept. A new copy uses storage too, so compare the quality and size before deciding whether to remove the original.",
                "Tools में Photo और Video Compressor से छोटी कॉपी बनाई जा सकती है। मूल फ़ाइल सुरक्षित रहती है। नई कॉपी भी जगह लेती है, इसलिए मूल हटाने से पहले गुणवत्ता और आकार देखें।",
                "Las herramientas de compresión guardan una copia; el original se conserva. Compara tamaño y calidad antes de eliminarlo.",
                "La compression crée une copie et conserve l’original. Comparez taille et qualité avant toute suppression.",
                "Komprimierung speichert eine Kopie; das Original bleibt erhalten. Vergleiche Größe und Qualität.");
        if(target(q)==0&&has(q,"(how much|how many (gb|mb)|kitna|कितना).{0,45}(recover|reclaim|free|khali|खाली)|why.{0,25}(storage|space)|storage.{0,15}(full|low)|phone.{0,15}full|memory full"))return new Reply(say(lang,
                "I won't guess how much space can be recovered. A Smart Scan can check accessible media and estimate cleanup candidates. You can review the results before approving anything.",
                "मैं खाली होने वाली जगह का अंदाज़ा नहीं लगाऊँगा। Smart Scan उपलब्ध मीडिया जाँचकर विकल्प दिखाएगा। कुछ हटाने से पहले आप परिणाम देख सकेंगे।",
                "No voy a inventar cuánto espacio se recuperará. Smart Scan puede revisar los archivos accesibles.",
                "Je ne vais pas inventer l’espace récupérable. Smart Scan peut examiner les médias accessibles.",
                "Ich schätze keinen Speichergewinn ohne Prüfung. Smart Scan kann zugängliche Medien prüfen."),0);
        int direct=AgentActions.route(q);
        if(direct>=0)return plan(lang,direct);
        int task=target(q);
        if(task>=0&&actionRequest(q))return plan(lang,task);
        if(q.matches("(what can you do|who are you|help|help me|kaise kaam karte ho|tum kya kar sakte ho|तुम क्या कर सकते हो)[?!. ]*"))return new Reply(AgentReplyLanguage.fallback(lang),-1);
        return null;
    }
    static Reply offline(String input,String lang,int previous){
        Reply local=local(input,lang,previous);if(local!=null)return local;
        if(scoped(input))return msg(lang,"I can help with that, but I need a more specific request. Do you want to review photos, large files, downloads, unused apps or overall storage?","मैं मदद कर सकता हूँ। बताइए—फ़ोटो, बड़ी फ़ाइलें, डाउनलोड, कम इस्तेमाल वाले ऐप या पूरा स्टोरेज जाँचना है?","¿Quieres revisar fotos, archivos grandes, descargas o almacenamiento?","Voulez-vous examiner les photos, les fichiers, les téléchargements ou le stockage ?","Möchtest du Fotos, große Dateien, Downloads oder Speicher prüfen?");
        return new Reply(AgentReplyLanguage.fallback(lang),-1);
    }
    private AgentIntelligence(){}
}
