"""
Fusion Model 학습 스크립트
Early Fusion / Cross-Attention Fusion 모델 학습
"""

import os
import argparse
import torch
import torch.nn as nn
from torch.optim import AdamW
from torch.optim.lr_scheduler import CosineAnnealingWarmRestarts
from tqdm import tqdm
from pathlib import Path
from typing import Dict, Optional
import json

from ..analysis.early_fusion_pipeline import EarlyFusionModel, FusionConfig
from ..analysis.cross_attention_pipeline import CrossAttentionFusionModel, CrossAttentionConfig
from .dataset import DataConfig, create_dataloaders


class Trainer:
    """Fusion 모델 학습기"""
    
    def __init__(
        self,
        model: nn.Module,
        train_loader,
        valid_loader,
        device: str = "cuda",
        learning_rate: float = 1e-4,
        weight_decay: float = 0.01,
        num_epochs: int = 20,
        save_dir: str = "./checkpoints"
    ):
        self.model = model.to(device)
        self.train_loader = train_loader
        self.valid_loader = valid_loader
        self.device = device
        self.num_epochs = num_epochs
        self.save_dir = Path(save_dir)
        self.save_dir.mkdir(parents=True, exist_ok=True)
        
        # Loss function
        self.criterion = nn.CrossEntropyLoss()
        
        # Optimizer (only trainable parameters)
        trainable_params = [p for p in model.parameters() if p.requires_grad]
        self.optimizer = AdamW(trainable_params, lr=learning_rate, weight_decay=weight_decay)
        
        # Scheduler
        self.scheduler = CosineAnnealingWarmRestarts(self.optimizer, T_0=5, T_mult=2)
        
        # Best metrics
        self.best_valid_acc = 0.0
        self.history = {"train_loss": [], "valid_loss": [], "valid_acc": []}
    
    def train_epoch(self) -> float:
        """한 에폭 학습"""
        self.model.train()
        total_loss = 0.0
        
        pbar = tqdm(self.train_loader, desc="Training")
        for batch in pbar:
            # Move to device
            input_values = batch["input_values"].to(self.device)
            audio_attention_mask = batch["audio_attention_mask"].to(self.device)
            input_ids = batch["input_ids"].to(self.device)
            text_attention_mask = batch["text_attention_mask"].to(self.device)
            labels = batch["labels"].to(self.device)
            
            # Forward
            self.optimizer.zero_grad()
            logits = self.model(
                audio_values=input_values,
                audio_attention_mask=audio_attention_mask,
                text_input_ids=input_ids,
                text_attention_mask=text_attention_mask
            )
            
            # Loss
            loss = self.criterion(logits, labels)
            
            # Backward
            loss.backward()
            torch.nn.utils.clip_grad_norm_(self.model.parameters(), max_norm=1.0)
            self.optimizer.step()
            
            total_loss += loss.item()
            pbar.set_postfix({"loss": f"{loss.item():.4f}"})
        
        return total_loss / len(self.train_loader)
    
    @torch.no_grad()
    def validate(self) -> Dict[str, float]:
        """검증"""
        self.model.eval()
        total_loss = 0.0
        correct = 0
        total = 0
        
        for batch in tqdm(self.valid_loader, desc="Validating"):
            input_values = batch["input_values"].to(self.device)
            audio_attention_mask = batch["audio_attention_mask"].to(self.device)
            input_ids = batch["input_ids"].to(self.device)
            text_attention_mask = batch["text_attention_mask"].to(self.device)
            labels = batch["labels"].to(self.device)
            
            logits = self.model(
                audio_values=input_values,
                audio_attention_mask=audio_attention_mask,
                text_input_ids=input_ids,
                text_attention_mask=text_attention_mask
            )
            
            loss = self.criterion(logits, labels)
            total_loss += loss.item()
            
            predictions = logits.argmax(dim=-1)
            correct += (predictions == labels).sum().item()
            total += labels.size(0)
        
        return {
            "loss": total_loss / len(self.valid_loader),
            "accuracy": correct / total
        }
    
    def train(self):
        """전체 학습 루프"""
        for epoch in range(self.num_epochs):
            print(f"\n=== Epoch {epoch + 1}/{self.num_epochs} ===")
            
            # Train
            train_loss = self.train_epoch()
            self.history["train_loss"].append(train_loss)
            
            # Validate
            valid_metrics = self.validate()
            self.history["valid_loss"].append(valid_metrics["loss"])
            self.history["valid_acc"].append(valid_metrics["accuracy"])
            
            # Scheduler step
            self.scheduler.step()
            
            print(f"Train Loss: {train_loss:.4f}")
            print(f"Valid Loss: {valid_metrics['loss']:.4f}, Valid Acc: {valid_metrics['accuracy']:.4f}")
            
            # Save best model
            if valid_metrics["accuracy"] > self.best_valid_acc:
                self.best_valid_acc = valid_metrics["accuracy"]
                self.save_checkpoint(epoch, is_best=True)
                print(f"✓ New best model saved! Accuracy: {self.best_valid_acc:.4f}")
            
            # Save periodic checkpoint
            if (epoch + 1) % 5 == 0:
                self.save_checkpoint(epoch)
        
        # Save training history
        self.save_history()
        
        print(f"\n=== Training Complete ===")
        print(f"Best Validation Accuracy: {self.best_valid_acc:.4f}")
    
    def save_checkpoint(self, epoch: int, is_best: bool = False):
        """체크포인트 저장"""
        filename = "best_model.pt" if is_best else f"checkpoint_epoch_{epoch + 1}.pt"
        path = self.save_dir / filename
        
        torch.save({
            "epoch": epoch,
            "model_state_dict": self.model.state_dict(),
            "optimizer_state_dict": self.optimizer.state_dict(),
            "scheduler_state_dict": self.scheduler.state_dict(),
            "best_valid_acc": self.best_valid_acc,
        }, path)
    
    def save_history(self):
        """학습 히스토리 저장"""
        path = self.save_dir / "training_history.json"
        with open(path, "w") as f:
            json.dump(self.history, f, indent=2)


def main():
    parser = argparse.ArgumentParser(description="Train Fusion Model")
    parser.add_argument("--model", type=str, choices=["early", "cross"], default="early")
    parser.add_argument("--audio_dir", type=str, required=True)
    parser.add_argument("--metadata", type=str, required=True)
    parser.add_argument("--epochs", type=int, default=20)
    parser.add_argument("--batch_size", type=int, default=8)
    parser.add_argument("--lr", type=float, default=1e-4)
    parser.add_argument("--save_dir", type=str, default="./checkpoints")
    parser.add_argument("--device", type=str, default="cuda" if torch.cuda.is_available() else "cpu")
    args = parser.parse_args()
    
    # Data config
    data_config = DataConfig(
        audio_dir=args.audio_dir,
        metadata_path=args.metadata
    )
    
    # Create dataloaders
    train_loader, valid_loader, _ = create_dataloaders(
        data_config,
        batch_size=args.batch_size
    )
    
    # Create model
    if args.model == "early":
        model_config = FusionConfig()
        model = EarlyFusionModel(model_config)
    else:
        model_config = CrossAttentionConfig()
        model = CrossAttentionFusionModel(model_config)
    
    # Train
    trainer = Trainer(
        model=model,
        train_loader=train_loader,
        valid_loader=valid_loader,
        device=args.device,
        learning_rate=args.lr,
        num_epochs=args.epochs,
        save_dir=args.save_dir
    )
    
    trainer.train()


if __name__ == "__main__":
    main()
