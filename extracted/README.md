# MARUF AI
বাংলা ভয়েস ও স্ক্রিনশট-ভিত্তিক চার্ট বিশ্লেষণ সহায়ক।

## APK
GitHub-এর Actions থেকে **Build MARUF AI APK** workflow চালান। সফল হলে artifact `MARUF-AI-APK` ডাউনলোড করুন।

## ব্যবহার ও সীমাবদ্ধতা
স্ক্রিন ক্যাপচার Android-এর MediaProjection permission দিয়ে হয়; প্রতিবার ব্যবহারকারীকে অনুমতি দিতে হবে। স্ক্রিনশট আপনার দেওয়া Vision API-তে পাঠানো হয়। API key গোপন রাখুন; production app-এ backend proxy ব্যবহার করা উচিত। API provider-এর OpenAI-compatible vision endpoint/model লাগবে। AI ভুল করতে পারে; এটি ট্রেড করে না এবং লাভ নিশ্চিত করে না।
