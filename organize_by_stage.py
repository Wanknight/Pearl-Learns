import os
import shutil
import datetime

# 定义各阶段对应的歌曲
stage_songs = {
    "萌芽期": [
        "Head Shoulders Knees & Toes",
        "One Little Finger",
        "Open Shut Them",
        "The Bath Song",
        "Hello Hello",
        "Put On Your Shoes",
        "The Breakfast Song",
        "Walking Walking"
    ],
    "联动期": [
        "Clean Up!",
        "Put On Your Shoes",
        "Follow Me"
    ],
    "爆发期": [
        "Five Little Monkeys",
        "Old MacDonald",
        "One Little Finger",
        "Yes I Can!"
    ],
    "表达期": [
        "Hello How Are You",
        "I'm Happy",
        "Skidamarink",
        "Make A Circle",
        "Put On Your Shoes",
        "The Wheels on the Bus"
    ]
}

# 定义源目录和目标目录的基础路径
source_audio_path = "./resources/audio"
source_video_path = "./resources/video"
target_audio_base = "./resources/audio"
target_video_base = "./resources/video"

# 定义日志文件路径
log_file_path = "./logs/organize_by_stage.log"

# 创建日志文件
with open(log_file_path, 'w', encoding='utf-8') as log_file:
    log_file.write("时间,源文件路径,目标文件路径,阶段,状态,错误信息\n")

# 初始化计数器
success_count = 0
failed_count = 0
skipped_count = 0

# 处理函数：根据文件名确定所属阶段
def get_file_stage(file_name):
    for stage, songs in stage_songs.items():
        for song in songs:
            if song in file_name:
                return stage
    return None

# 处理音频文件
def process_files(source_path, target_base, file_type):
    global success_count, failed_count, skipped_count
    
    # 获取源目录下的所有文件
    files = [f for f in os.listdir(source_path) if os.path.isfile(os.path.join(source_path, f))]
    
    for file_name in files:
        # 跳过子目录
        if os.path.isdir(os.path.join(source_path, file_name)):
            continue
        
        # 获取文件的完整路径
        source_file_path = os.path.join(source_path, file_name)
        
        # 确定文件所属阶段
        stage = get_file_stage(file_name)
        
        if stage:
            # 确定目标路径
            target_dir = os.path.join(target_base, stage)
            target_file_path = os.path.join(target_dir, file_name)
            
            try:
                # 移动文件
                shutil.move(source_file_path, target_file_path)
                
                # 记录成功日志
                with open(log_file_path, 'a', encoding='utf-8') as log_file:
                    log_entry = f"{datetime.datetime.now()},{source_file_path},{target_file_path},{stage},成功,\n"
                    log_file.write(log_entry)
                
                print(f"成功移动 {file_type} 文件: {file_name} -> {stage}")
                success_count += 1
                
            except Exception as e:
                # 记录失败日志
                with open(log_file_path, 'a', encoding='utf-8') as log_file:
                    log_entry = f"{datetime.datetime.now()},{source_file_path},,{stage},失败,{str(e)}\n"
                    log_file.write(log_entry)
                
                print(f"移动 {file_type} 文件失败: {file_name} - {str(e)}")
                failed_count += 1
        else:
            # 记录跳过日志
            with open(log_file_path, 'a', encoding='utf-8') as log_file:
                log_entry = f"{datetime.datetime.now()},{source_file_path},,,跳过,未匹配到任何阶段\n"
                log_file.write(log_entry)
            
            print(f"跳过 {file_type} 文件: {file_name} - 未匹配到任何阶段")
            skipped_count += 1

# 执行文件处理
print("开始处理音频文件...")
process_files(source_audio_path, target_audio_base, "音频")

print("\n开始处理视频文件...")
process_files(source_video_path, target_video_base, "视频")

# 生成处理报告
report = f"\n=== 文件按阶段组织报告 ===\n"
report += f"总处理文件数: {success_count + failed_count + skipped_count}\n"
report += f"成功移动: {success_count} 个文件\n"
report += f"移动失败: {failed_count} 个文件\n"
report += f"跳过文件: {skipped_count} 个文件\n"
report += f"日志文件: {log_file_path}\n"

# 将报告写入日志文件
with open(log_file_path, 'a', encoding='utf-8') as log_file:
    log_file.write(report)

# 打印报告
print(report)